package com.micro.platform.system.utils;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomUtilsSecurityTest {

    @Test
    void randomHelpersUseSecureRandom() throws Exception {
        Field stringField = StringUtils.class.getDeclaredField("RANDOM");
        Field cryptoField = CryptoUtils.class.getDeclaredField("RANDOM");
        assertEquals(SecureRandom.class, stringField.getType());
        assertEquals(SecureRandom.class, cryptoField.getType());

        String random = StringUtils.randomString(24);
        String numeric = StringUtils.randomNumeric(6);
        String salt = CryptoUtils.generateSalt(16);
        assertEquals(24, random.length());
        assertTrue(random.matches("[A-Za-z0-9]+"));
        assertEquals(6, numeric.length());
        assertTrue(numeric.matches("\\d+"));
        assertEquals(16, salt.length());
        assertTrue(salt.matches("[0-9a-f]+"));
    }
}
