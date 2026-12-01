package com.vsaas.common.security;

import com.vsaas.common.core.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordPolicyTest {
    @Test
    void acceptsStrong() {
        assertDoesNotThrow(() -> PasswordPolicy.check("Vsaas2026Secure"));
    }

    @Test
    void rejectsWeak() {
        assertThrows(BusinessException.class, () -> PasswordPolicy.check(null));
        assertThrows(BusinessException.class, () -> PasswordPolicy.check("short1"));
        assertThrows(BusinessException.class, () -> PasswordPolicy.check("onlyletterslong"));
        assertThrows(BusinessException.class, () -> PasswordPolicy.check("12345678901"));
    }
}
