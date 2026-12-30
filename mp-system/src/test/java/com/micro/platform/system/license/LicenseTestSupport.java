package com.micro.platform.system.license;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;

final class LicenseTestSupport {

    private LicenseTestSupport() {
    }

    static KeyPair keyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    static LicenseProperties properties(Path license, KeyPair pair) {
        LicenseProperties properties = new LicenseProperties();
        properties.setEnabled(true);
        properties.setFile(license.toString());
        properties.setPublicKey(Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
        properties.setEnforce(false);
        return properties;
    }

    static Path writeLicense(Path path, KeyPair pair, Instant issuedAt, Instant expiresAt) throws Exception {
        Map<String, Object> payload = Map.of(
                "version", 1,
                "licenseId", "L-TEST",
                "customer", "测试客户",
                "edition", "enterprise",
                "issuedAt", issuedAt.toString(),
                "expiresAt", expiresAt.toString(),
                "maxUsers", 100,
                "features", List.of("workorder", "sso"));
        byte[] payloadBytes = new ObjectMapper().writeValueAsBytes(payload);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(pair.getPrivate());
        signature.update(payloadBytes);
        byte[] signed = signature.sign();

        LicenseFile file = new LicenseFile(
                Base64.getEncoder().encodeToString(payloadBytes),
                Base64.getEncoder().encodeToString(signed));
        Files.createDirectories(path.getParent());
        Files.writeString(path, new ObjectMapper().writeValueAsString(file), StandardCharsets.UTF_8);
        return path;
    }

    static MutableClock clock(Instant instant) {
        return new MutableClock(instant);
    }

    static final class MutableClock extends Clock {

        private volatile Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void set(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
