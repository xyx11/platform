package com.micro.platform.auth.mfa;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpTest {

    private static final String RFC_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @Test
    void matchesRfc6238Vector() {
        assertEquals("94287082", Totp.generate(RFC_SECRET, Instant.ofEpochSecond(59), 8, 30));
        assertEquals("07081804", Totp.generate(RFC_SECRET, Instant.ofEpochSecond(1111111109), 8, 30));
    }

    @Test
    void verifiesCurrentWindowAndRejectsWrongCode() {
        String secret = Totp.generateSecret();
        Instant now = Instant.ofEpochSecond(1_700_000_000);
        String code = Totp.generate(secret, now, 6, 30);
        assertTrue(Totp.verify(secret, code, now, 6, 30, 1));
        assertFalse(Totp.verify(secret, "000000", now, 6, 30, 0));
    }

    @Test
    void base32RoundTrips() {
        byte[] data = "12345678901234567890".getBytes();
        assertArrayEquals(data, Totp.base32Decode(Totp.base32Encode(data)));
    }

    @Test
    void cryptoRoundTripsAndRejectsWrongKey() {
        MfaProperties properties = new MfaProperties();
        properties.setSecretKey(Base64.getEncoder().encodeToString(new byte[32]));
        MfaCrypto crypto = new MfaCrypto(properties);
        String encrypted = crypto.encrypt("JBSWY3DPEHPK3PXP");
        assertEquals("JBSWY3DPEHPK3PXP", crypto.decrypt(encrypted));

        MfaProperties other = new MfaProperties();
        other.setSecretKey(Base64.getEncoder().encodeToString("x".repeat(32).getBytes()));
        assertThrowsForWrongKey(new MfaCrypto(other), encrypted);
    }

    private void assertThrowsForWrongKey(MfaCrypto crypto, String encrypted) {
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> crypto.decrypt(encrypted));
    }

    private static void assertArrayEquals(byte[] expected, byte[] actual) {
        org.junit.jupiter.api.Assertions.assertArrayEquals(expected, actual);
    }
}
