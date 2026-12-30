package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.micro.platform.system.license.LicenseTestSupport.clock;
import static com.micro.platform.system.license.LicenseTestSupport.keyPair;
import static com.micro.platform.system.license.LicenseTestSupport.properties;
import static com.micro.platform.system.license.LicenseTestSupport.writeLicense;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LicenseEnforcementInterceptorTest {

    private static final Instant NOW = Instant.parse("2026-12-26T08:00:00Z");

    @TempDir
    Path tempDir;

    @Test
    void allowsBusinessRequestWhileLicenseIsValid() throws Exception {
        Fixture fixture = fixture(NOW.plus(30, ChronoUnit.DAYS));
        fixture.service.load();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = fixture.interceptor.preHandle(request("GET", "/system/user/list"), response, new Object());

        assertTrue(allowed);
        assertEquals(200, response.getStatus());
        assertEquals(0, response.getContentLength());
    }

    @Test
    void blocksBusinessRequestImmediatelyAfterExpiry() throws Exception {
        Fixture fixture = fixture(NOW.plus(1, ChronoUnit.MINUTES));
        fixture.service.load();
        fixture.clock.set(NOW.plus(2, ChronoUnit.MINUTES));
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = fixture.interceptor.preHandle(request("POST", "/system/user/add"), response, new Object());

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals(LicenseEnforcementInterceptor.LICENSE_INVALID_CODE, body.path("code").asInt());
        assertTrue(body.path("message").asText().contains("过期"));
    }

    @Test
    void optionsPreflightIsNotBlocked() throws Exception {
        Fixture fixture = fixture(NOW.plus(1, ChronoUnit.MINUTES));
        fixture.service.load();
        fixture.clock.set(NOW.plus(2, ChronoUnit.MINUTES));
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = fixture.interceptor.preHandle(request("OPTIONS", "/system/user/list"), response, new Object());

        assertTrue(allowed);
    }

    @Test
    void nonEnforcingModeKeepsLegacyBehavior() throws Exception {
        Fixture fixture = fixture(NOW.minus(1, ChronoUnit.DAYS));
        fixture.properties.setEnforce(false);
        fixture.service.load();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = fixture.interceptor.preHandle(request("GET", "/system/user/list"), response, new Object());

        assertTrue(allowed);
    }

    private MockHttpServletRequest request(String method, String path) {
        return new MockHttpServletRequest(method, path);
    }

    private Fixture fixture(Instant expiresAt) throws Exception {
        KeyPair pair = keyPair();
        Instant issuedAt = expiresAt.isBefore(NOW)
                ? expiresAt.minus(1, ChronoUnit.DAYS)
                : NOW.minus(1, ChronoUnit.DAYS);
        Path license = writeLicense(tempDir.resolve("license.json"), pair, issuedAt, expiresAt);
        LicenseProperties properties = properties(license, pair);
        properties.setEnforce(true);
        LicenseTestSupport.MutableClock clock = clock(NOW);
        LicenseService service = new LicenseService(properties, new ObjectMapper(), clock);
        return new Fixture(properties, clock, service,
                new LicenseEnforcementInterceptor(service, new ObjectMapper()));
    }

    private record Fixture(LicenseProperties properties, LicenseTestSupport.MutableClock clock,
                           LicenseService service, LicenseEnforcementInterceptor interceptor) {
    }
}
