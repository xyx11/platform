package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.scheduling.annotation.Scheduled;

import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.micro.platform.system.license.LicenseTestSupport.clock;
import static com.micro.platform.system.license.LicenseTestSupport.keyPair;
import static com.micro.platform.system.license.LicenseTestSupport.properties;
import static com.micro.platform.system.license.LicenseTestSupport.writeLicense;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LicenseScheduledGuardTest {

    private static final Instant NOW = Instant.parse("2026-12-26T08:00:00Z");

    @TempDir
    Path tempDir;

    @Test
    void skipsScheduledTaskAfterExpiryAndResumesAfterRenewal() throws Exception {
        KeyPair pair = keyPair();
        Path license = tempDir.resolve("license.json");
        writeLicense(license, pair, NOW.minus(1, ChronoUnit.DAYS), NOW.plus(1, ChronoUnit.MINUTES));
        LicenseProperties properties = properties(license, pair);
        properties.setEnforce(true);
        LicenseTestSupport.MutableClock clock = clock(NOW);
        LicenseService service = new LicenseService(properties, new ObjectMapper(), clock);
        service.load();

        ScheduledTask target = new ScheduledTask();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new LicenseScheduledGuard(service));
        ScheduledTask proxy = factory.getProxy();

        proxy.run();
        assertEquals(1, target.invocations);

        clock.set(NOW.plus(2, ChronoUnit.MINUTES));
        proxy.run();
        assertEquals(1, target.invocations);

        writeLicense(license, pair, NOW.minus(1, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS));
        service.reload();
        proxy.run();
        assertEquals(2, target.invocations);
    }

    static class ScheduledTask {

        int invocations;

        @Scheduled(fixedDelay = 1000L)
        public void run() {
            invocations++;
        }
    }
}
