package com.micro.platform.auth.security;

import com.micro.platform.common.redis.util.RedisUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 登录失败锁定：按 用户名+IP 计数，避免全局锁定管理员账号被恶意利用。
 */
@Component
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);
    private static final String PREFIX = "auth:login:fail:";

    private final RedisUtil redisUtil;
    private final AuthSecurityProperties properties;

    public LoginAttemptService(RedisUtil redisUtil, AuthSecurityProperties properties) {
        this.redisUtil = redisUtil;
        this.properties = properties;
    }

    public boolean isLocked(String username, String ip) {
        if (!properties.isEnabled() || properties.getMaxFailures() <= 0) {
            return false;
        }
        try {
            Object value = redisUtil.get(key(username, ip));
            if (value == null) {
                return false;
            }
            long failures = value instanceof Number number ? number.longValue()
                    : Long.parseLong(String.valueOf(value));
            return failures >= properties.getMaxFailures();
        } catch (Exception e) {
            log.warn("读取登录失败计数失败，按未锁定处理：{}", e.getMessage());
            return false;
        }
    }

    public long remainingLockMinutes(String username, String ip) {
        try {
            Long ttl = redisUtil.getExpire(key(username, ip));
            if (ttl == null || ttl <= 0) {
                return properties.getLockMinutes();
            }
            return Math.max(1, (ttl + 59) / 60);
        } catch (Exception e) {
            return properties.getLockMinutes();
        }
    }

    public void recordFailure(String username, String ip) {
        if (!properties.isEnabled() || properties.getMaxFailures() <= 0) {
            return;
        }
        String key = key(username, ip);
        try {
            Long count = redisUtil.increment(key);
            if (count == null) {
                return;
            }
            if (count == 1) {
                redisUtil.expire(key, properties.getFailureWindowMinutes(), TimeUnit.MINUTES);
            }
            if (count >= properties.getMaxFailures()) {
                redisUtil.expire(key, properties.getLockMinutes(), TimeUnit.MINUTES);
                log.warn("登录失败次数达到上限，锁定 {} 分钟：user={}, ip={}",
                        properties.getLockMinutes(), username, ip);
            }
        } catch (Exception e) {
            log.warn("记录登录失败次数失败：{}", e.getMessage());
        }
    }

    public void clear(String username, String ip) {
        try {
            redisUtil.delete(key(username, ip));
        } catch (Exception e) {
            log.warn("清除登录失败计数失败：{}", e.getMessage());
        }
    }

    private String key(String username, String ip) {
        String raw = (username == null ? "" : username.trim().toLowerCase(Locale.ROOT))
                + "|" + (ip == null ? "" : ip.trim());
        return PREFIX + sha256(raw);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
