package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static com.micro.platform.system.license.LicenseTestSupport.clock;
import static com.micro.platform.system.license.LicenseTestSupport.keyPair;
import static com.micro.platform.system.license.LicenseTestSupport.properties;
import static com.micro.platform.system.license.LicenseTestSupport.writeLicense;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LicenseServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-26T08:00:00Z");

    @TempDir
    Path tempDir;

    @Test
    void validLicenseLoads() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        LicenseService service = service(properties(license, pair), clock(NOW));

        service.load();

        assertTrue(service.status().valid());
        assertEquals("测试客户", service.status().customer());
        assertTrue(service.status().daysRemaining() >= 29);
    }

    @Test
    void expiredLicenseIsInvalid() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(2, ChronoUnit.DAYS), NOW.minus(1, ChronoUnit.DAYS));
        LicenseService service = service(properties(license, pair), clock(NOW));

        service.load();

        assertFalse(service.status().valid());
        assertTrue(service.status().message().contains("过期"));
    }

    @Test
    void tamperedPayloadIsRejected() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        ObjectMapper mapper = new ObjectMapper();
        LicenseFile original = mapper.readValue(license.toFile(), LicenseFile.class);
        byte[] payload = Base64.getDecoder().decode(original.payload());
        payload[0] ^= 0x01;
        LicenseFile tampered = new LicenseFile(
                Base64.getEncoder().encodeToString(payload), original.signature());
        Files.write(license, mapper.writeValueAsBytes(tampered));
        LicenseService service = service(properties(license, pair), clock(NOW));

        service.load();

        assertFalse(service.status().valid());
        assertTrue(service.status().message().contains("签名"));
    }

    @Test
    void enforceFailsStartupWhenInvalid() throws Exception {
        LicenseProperties properties = properties(tempDir.resolve("missing.json"), keyPair());
        properties.setEnforce(true);
        LicenseService service = service(properties, clock(NOW));

        assertThrows(IllegalStateException.class, service::load);
    }

    @Test
    void expiresWhileRunningWithoutReload() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(1, ChronoUnit.DAYS), NOW.plus(1, ChronoUnit.MINUTES));
        LicenseTestSupport.MutableClock clock = clock(NOW);
        LicenseProperties properties = properties(license, pair);
        properties.setEnforce(true);
        LicenseService service = service(properties, clock);
        service.load();
        assertTrue(service.isOperational());

        clock.set(NOW.plus(2, ChronoUnit.MINUTES));

        assertFalse(service.status().valid());
        assertFalse(service.isOperational());
        assertTrue(service.status().message().contains("过期"));
    }

    @Test
    void clockRollbackIsRejectedAndRecoversAfterClockIsFixed() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        LicenseTestSupport.MutableClock clock = clock(NOW);
        LicenseService service = service(properties(license, pair), clock);
        service.load();

        clock.set(NOW.plus(5, ChronoUnit.DAYS));
        assertTrue(service.status().valid());

        clock.set(NOW.plus(1, ChronoUnit.HOURS));
        assertFalse(service.status().valid());
        assertTrue(service.status().message().contains("时钟回拨"));

        clock.set(NOW.plus(5, ChronoUnit.DAYS));
        assertTrue(service.status().valid());
    }

    @Test
    void clockWatermarkSurvivesRestart() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        LicenseProperties properties = properties(license, pair);
        LicenseTestSupport.MutableClock firstClock = clock(NOW);
        LicenseService first = service(properties, firstClock);
        first.load();

        firstClock.set(NOW.plus(5, ChronoUnit.DAYS));
        assertTrue(first.status().valid());

        LicenseService restarted = service(properties, clock(NOW.plus(1, ChronoUnit.DAYS)));
        restarted.load();

        assertFalse(restarted.status().valid());
        assertTrue(restarted.status().message().contains("时钟回拨"));
    }

    @Test
    void licenseIsNotUsableBeforeIssuedAt() throws Exception {
        KeyPair pair = keyPair();
        Path license = writeLicense(tempDir.resolve("license.json"), pair,
                NOW.plus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        LicenseService service = service(properties(license, pair), clock(NOW));

        service.load();

        assertFalse(service.status().valid());
        assertTrue(service.status().message().contains("尚未生效"));
    }

    @Test
    void reloadValidLicenseAfterExpiryRestoresAccess() throws Exception {
        KeyPair pair = keyPair();
        Path license = tempDir.resolve("license.json");
        writeLicense(license, pair, NOW.minus(1, ChronoUnit.DAYS), NOW.plus(1, ChronoUnit.MINUTES));
        LicenseTestSupport.MutableClock clock = clock(NOW);
        LicenseProperties properties = properties(license, pair);
        properties.setEnforce(true);
        LicenseService service = service(properties, clock);
        service.load();

        clock.set(NOW.plus(2, ChronoUnit.MINUTES));
        assertFalse(service.status().valid());

        writeLicense(license, pair, NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        LicenseStatus reloaded = service.reload();

        assertTrue(reloaded.valid());
        assertTrue(service.isOperational());
    }

    private LicenseService service(LicenseProperties properties, LicenseTestSupport.MutableClock clock) {
        return new LicenseService(properties, new ObjectMapper(), clock);
    }
}
