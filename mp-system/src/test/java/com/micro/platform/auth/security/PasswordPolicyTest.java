package com.micro.platform.auth.security;

import com.micro.platform.common.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy(new AuthSecurityProperties());

    @Test
    void acceptsStrongPassword() {
        assertDoesNotThrow(() -> policy.validate("Admin123"));
    }

    @Test
    void rejectsShortPassword() {
        assertThrows(BusinessException.class, () -> policy.validate("Ab1"));
    }

    @Test
    void rejectsMissingUpperLowerOrDigit() {
        assertThrows(BusinessException.class, () -> policy.validate("admin123"));
        assertThrows(BusinessException.class, () -> policy.validate("ADMIN123"));
        assertThrows(BusinessException.class, () -> policy.validate("Adminabc"));
    }

    @Test
    void rejectsTooLongPasswordForBcrypt() {
        assertThrows(BusinessException.class, () -> policy.validate("A1" + "a".repeat(80)));
    }
}
