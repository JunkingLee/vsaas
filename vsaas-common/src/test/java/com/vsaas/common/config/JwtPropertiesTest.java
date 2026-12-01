package com.vsaas.common.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtPropertiesTest {

    @Test
    void missingSecretRefusesToStart() {
        assertThrows(IllegalStateException.class, () -> new JwtProperties().validate());
    }

    @Test
    void burnedDefaultSecretRefused() {
        JwtProperties p = new JwtProperties();
        p.setSecret("vsaas-jwt-secret-key-2026-please-change-it-to-very-long-string-at-least-32-bytes");
        assertThrows(IllegalStateException.class, p::validate);
    }

    @Test
    void shortSecretRefused() {
        JwtProperties p = new JwtProperties();
        p.setSecret("short");
        assertThrows(IllegalStateException.class, p::validate);
    }

    @Test
    void strongSecretAccepted() {
        JwtProperties p = new JwtProperties();
        p.setSecret("a-sufficiently-long-random-secret-0123456789abcdef");
        assertDoesNotThrow(p::validate);
    }
}
