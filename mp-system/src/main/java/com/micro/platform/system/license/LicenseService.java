package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

/**
 * 离线 RSA License 校验：payload 原文签名，不重新序列化，避免字段顺序影响。
 *
 * <p>签名结果会被缓存，但到期时间和时钟回拨每次读取状态时都会重新判断，
 * 因此无需重启即可在运行期间执行到期限制。</p>
 */
@Service
public class LicenseService {

    private static final Logger log = LoggerFactory.getLogger(LicenseService.class);
    private static final Duration CLOCK_STATE_WRITE_INTERVAL = Duration.ofMinutes(1);

    private final LicenseProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Object clockStateLock = new Object();

    /** 最近一次读取/验签结果；status() 在此基础上实时判断有效期。 */
    private volatile LicenseCheck licenseCheck;
    private volatile Instant lastSeen;
    private volatile Instant lastPersisted;
    private volatile boolean clockStateLoaded;
    private volatile boolean clockPersistenceWarningLogged;

    @Autowired
    public LicenseService(LicenseProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, Clock.systemUTC());
    }

    /** 允许测试注入可控时钟。 */
    public LicenseService(LicenseProperties properties, ObjectMapper objectMapper, Clock clock) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @PostConstruct
    public void load() {
        if (!properties.isEnabled()) {
            return;
        }
        synchronized (this) {
            this.licenseCheck = readLicense();
        }
        LicenseStatus current = status();
        logStatus(current);
        if (properties.isEnabled() && properties.isEnforce() && !current.valid()) {
            throw new IllegalStateException("License 校验失败：" + current.message());
        }
    }

    public LicenseStatus status() {
        if (!properties.isEnabled()) {
            return new LicenseStatus(false, false, null, null, null, null, null, null,
                    List.of(), null, "License 未启用");
        }
        LicenseCheck current = ensureCheck();
        if (current.payload() == null) {
            return new LicenseStatus(true, false, null, null, null, null, null, null,
                    List.of(), null, current.error());
        }

        LicensePayload payload = current.payload();
        Instant issuedAt;
        Instant expiresAt;
        try {
            issuedAt = Instant.parse(payload.issuedAt());
            expiresAt = Instant.parse(payload.expiresAt());
        } catch (DateTimeParseException | NullPointerException e) {
            return new LicenseStatus(true, false, payload.customer(), payload.edition(),
                    payload.licenseId(), payload.issuedAt(), payload.expiresAt(), payload.maxUsers(),
                    features(payload), null, "License 时间格式无效");
        }

        Instant now = clock.instant();
        ClockObservation observation = observeClock(now);
        if (observation.rollback()) {
            return status(payload, false, null, "系统时间异常：检测到时钟回拨，上次观测时间 "
                    + observation.watermark());
        }
        if (now.isBefore(issuedAt)) {
            return status(payload, false, null, "License 尚未生效：" + payload.issuedAt());
        }
        if (!now.isBefore(expiresAt)) {
            return status(payload, false, 0L, "License 已过期：" + payload.expiresAt());
        }

        long days = ChronoUnit.DAYS.between(now, expiresAt);
        return status(payload, true, days, "License 有效");
    }

    /**
     * 读取当前 License 文件并重新验签。时钟水位不会因 reload 而回退。
     */
    public LicenseStatus reload() {
        if (!properties.isEnabled()) {
            return status();
        }
        synchronized (this) {
            this.licenseCheck = readLicense();
        }
        LicenseStatus current = status();
        logStatus(current);
        return current;
    }

    /**
     * 业务功能是否可用。未启用或未强制时保持原有行为；启用强制后按当前时间实时判断。
     */
    public boolean isOperational() {
        if (!properties.isEnabled() || !properties.isEnforce()) {
            return true;
        }
        return status().valid();
    }

    public boolean isEnforced() {
        return properties.isEnabled() && properties.isEnforce();
    }

    private LicenseCheck ensureCheck() {
        LicenseCheck current = licenseCheck;
        if (current == null) {
            synchronized (this) {
                current = licenseCheck;
                if (current == null) {
                    current = readLicense();
                    licenseCheck = current;
                }
            }
        }
        return current;
    }

    private LicenseCheck readLicense() {
        if (!StringUtils.hasText(properties.getFile()) || !StringUtils.hasText(properties.getPublicKey())) {
            return LicenseCheck.invalid("缺少 license.file 或 license.public-key");
        }
        try {
            Path path = Path.of(properties.getFile());
            if (!Files.isRegularFile(path)) {
                return LicenseCheck.invalid("License 文件不存在：" + properties.getFile());
            }
            LicenseFile file = objectMapper.readValue(path.toFile(), LicenseFile.class);
            byte[] payloadBytes = Base64.getDecoder().decode(file.payload());
            byte[] signatureBytes = Base64.getDecoder().decode(file.signature());
            PublicKey publicKey = publicKey(properties.getPublicKey());
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(publicKey);
            verifier.update(payloadBytes);
            if (!verifier.verify(signatureBytes)) {
                return LicenseCheck.invalid("License 签名校验失败");
            }
            LicensePayload payload = objectMapper.readValue(payloadBytes, LicensePayload.class);
            if (payload.version() != 1) {
                return LicenseCheck.invalid("不支持的 License 版本：" + payload.version());
            }
            Instant issuedAt = Instant.parse(payload.issuedAt());
            Instant expiresAt = Instant.parse(payload.expiresAt());
            if (!expiresAt.isAfter(issuedAt)) {
                return LicenseCheck.invalid("License 时间无效：到期时间必须晚于签发时间");
            }
            return new LicenseCheck(payload, null);
        } catch (Exception e) {
            log.warn("License 读取/校验失败：{}", e.getMessage());
            return LicenseCheck.invalid("License 读取失败：" + e.getMessage());
        }
    }

    private LicenseStatus status(LicensePayload payload, boolean valid, Long daysRemaining, String message) {
        return new LicenseStatus(true, valid, payload.customer(), payload.edition(),
                payload.licenseId(), payload.issuedAt(), payload.expiresAt(), payload.maxUsers(),
                features(payload), daysRemaining, message);
    }

    private List<String> features(LicensePayload payload) {
        return payload.features() == null ? List.of() : payload.features();
    }

    private void logStatus(LicenseStatus current) {
        if (current.valid()) {
            log.info("License 有效：customer={}, edition={}, expiresAt={}",
                    current.customer(), current.edition(), current.expiresAt());
        } else if (properties.isEnabled()) {
            log.warn("License 无效：{}", current.message());
        }
    }

    /**
     * 时钟水位单调递增并尽量持久化，防止将系统时间调回有效期内来绕过到期限制。
     */
    private ClockObservation observeClock(Instant now) {
        synchronized (clockStateLock) {
            if (!clockStateLoaded) {
                clockStateLoaded = true;
                Instant persisted = readClockState();
                lastPersisted = persisted;
                if (persisted != null) {
                    lastSeen = persisted;
                }
            }

            Instant watermark = lastSeen;
            long toleranceSeconds = Math.max(0L, properties.getClockRollbackToleranceSeconds());
            if (watermark != null && now.plusSeconds(toleranceSeconds).isBefore(watermark)) {
                return new ClockObservation(true, watermark);
            }
            if (watermark == null || now.isAfter(watermark)) {
                lastSeen = now;
            }

            Instant highWaterMark = lastSeen;
            if (highWaterMark != null && (lastPersisted == null
                    || highWaterMark.isAfter(lastPersisted.plus(CLOCK_STATE_WRITE_INTERVAL)))) {
                if (persistClockState(highWaterMark)) {
                    lastPersisted = highWaterMark;
                }
            }
            return new ClockObservation(false, highWaterMark);
        }
    }

    private Path clockStatePath() {
        if (StringUtils.hasText(properties.getStateFile())) {
            return Path.of(properties.getStateFile());
        }
        if (StringUtils.hasText(properties.getFile())) {
            return Path.of(properties.getFile() + ".last-seen");
        }
        return null;
    }

    private Instant readClockState() {
        Path path = clockStatePath();
        if (path == null || !Files.isRegularFile(path)) {
            return null;
        }
        try {
            return Instant.ofEpochMilli(Long.parseLong(Files.readString(path, StandardCharsets.UTF_8).trim()));
        } catch (IOException | NumberFormatException e) {
            log.warn("License 时钟水位文件无法读取，将忽略：{}", path);
            return null;
        }
    }

    private boolean persistClockState(Instant highWaterMark) {
        Path path = clockStatePath();
        if (path == null) {
            return false;
        }
        Path absolute = path.toAbsolutePath();
        try {
            Path parent = absolute.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = absolute.resolveSibling(absolute.getFileName() + ".tmp");
            Files.writeString(temp, Long.toString(highWaterMark.toEpochMilli()), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            if (!clockPersistenceWarningLogged) {
                clockPersistenceWarningLogged = true;
                log.warn("无法写入 License 时钟水位文件 {}：{}；本次进程仍会检测时钟回拨，"
                        + "但重启后的保护会减弱。请配置可写的 license.state-file。", absolute, e.getMessage());
            }
            return false;
        }
    }

    private PublicKey publicKey(String base64) throws Exception {
        byte[] der = Base64.getDecoder().decode(base64.trim());
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
    }

    private record LicenseCheck(LicensePayload payload, String error) {
        private static LicenseCheck invalid(String message) {
            return new LicenseCheck(null, message);
        }
    }

    private record ClockObservation(boolean rollback, Instant watermark) {
    }
}
