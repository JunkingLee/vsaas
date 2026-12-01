package com.vsaas.common.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignedTokenServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-0123456789";
    private final SignedTokenService svc = new SignedTokenService(SECRET);

    @Test
    void roundTrip() {
        String t = svc.sign("play", "1_1001", 60);
        assertEquals("1_1001", svc.verify("play", t).orElseThrow());
    }

    @Test
    void purposeIsBound() {
        String t = svc.sign("play", "1_1001", 60);
        assertTrue(svc.verify("publish", t).isEmpty(), "播放令牌不能当推流令牌用");
    }

    @Test
    void expired() {
        assertTrue(svc.verify("play", svc.sign("play", "x", -1)).isEmpty());
    }

    @Test
    void tamperedSubjectRejected() {
        String t = svc.sign("play", "1_1001", 60);
        String[] p = t.split("\\.");
        String forged = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("2_1001".getBytes()) + "." + p[1] + "." + p[2];
        assertTrue(svc.verify("play", forged).isEmpty(), "不能把别的租户的流冒充进来");
    }

    @Test
    void garbageRejected() {
        assertTrue(svc.verify("play", null).isEmpty());
        assertTrue(svc.verify("play", "a.b").isEmpty());
        assertTrue(svc.verify("play", "a.notnum.c").isEmpty());
    }

    @Test
    void weakSecretRefusesToStart() {
        assertThrows(IllegalStateException.class, () -> new SignedTokenService("short"));
        assertThrows(IllegalStateException.class, () -> new SignedTokenService(""));
    }

    @Test
    void playTokenBoundToStreamKey() {
        PlayTokenService play = new PlayTokenService(svc, 60, 60);
        String token = play.signPlay("1_1001");
        assertTrue(play.verifyPlay("1_1001", token));
        assertFalse(play.verifyPlay("2_1001", token));
        assertFalse(play.verifyPublish("1_1001", token));
    }
}
