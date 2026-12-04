package com.vsaas.common.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SecretGuardTest {

    @Test
    void nullAndBlankRejected() {
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k", null, 32));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k", "", 32));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k", "   ", 32));
    }

    @Test
    void tooShortRejected() {
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k", "short", 32));
    }

    @Test
    void burnedPlaceholdersRejected() {
        // 这些值都曾在仓库里出现过，一旦进过 Git 就视为已泄露
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("jwt",
                "vsaas-jwt-secret-key-2026-please-change-it-to-very-long-string-at-least-32-bytes", 32));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("internal",
                "dev-only-internal-secret-0123456789abcd", 32));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("hook",
                "dev-hook-secret-change-me", 16));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("hook",
                "vsaas-hook-secret-change-me", 16));
    }

    @Test
    void weakPrefixOrSubstringRejected() {
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k",
                "change-me-but-long-enough-to-pass-length-check-000000", 32));
        assertThrows(IllegalStateException.class, () -> SecretGuard.require("k",
                "please-change-this-value-0123456789abcdefghij", 32));
    }

    @Test
    void strongSecretAccepted() {
        assertDoesNotThrow(() -> SecretGuard.require("k",
                "a-sufficiently-long-random-secret-0123456789abcdef", 32));
        assertFalse(SecretGuard.isWeak("a-sufficiently-long-random-secret-0123456789abcdef"));
        assertTrue(SecretGuard.isWeak("dev-anything"));
    }
}
