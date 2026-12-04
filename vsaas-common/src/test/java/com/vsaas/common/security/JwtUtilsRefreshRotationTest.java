package com.vsaas.common.security;

import com.vsaas.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsRefreshRotationTest {

    private JwtUtils jwt;

    @BeforeEach
    void setUp() {
        JwtProperties p = new JwtProperties();
        p.setSecret("unit-test-jwt-secret-unit-test-jwt-secret-0123456789");
        jwt = new JwtUtils(p);
    }

    @Test
    void refreshTokenCarriesProvidedJti() {
        String token = jwt.generateRefreshToken(7L, 3L, 0, "jti-1");
        Claims c = jwt.parse(token);
        assertEquals("jti-1", c.getId());
        assertEquals(JwtUtils.TYPE_REFRESH, c.get("typ", String.class));
        assertEquals(0, ((Number) c.get("tv")).intValue());
    }

    @Test
    void generatedJtiIsUniquePerCall() {
        String a = jwt.parse(jwt.generateRefreshToken(7L, 3L, 0)).getId();
        String b = jwt.parse(jwt.generateRefreshToken(7L, 3L, 0)).getId();
        assertNotNull(a);
        assertNotEquals(a, b, "每次签发都必须换新的 jti，否则轮换形同虚设");
    }

    @Test
    void refreshTokenStillCannotBeUsedAsAccessToken() {
        assertThrows(io.jsonwebtoken.JwtException.class,
                () -> jwt.toPrincipal(jwt.generateRefreshToken(7L, 3L, 0, "jti-1")));
    }

    @Test
    void accessTokenIsUnaffectedByJtiRotation() {
        String access = jwt.generateAccessToken(7L, 3L, "bob", List.of("OPERATOR"), false);
        assertEquals(7L, jwt.toPrincipal(access).userId());
    }

    @Test
    void jtiMatchSemantics() {
        assertTrue(JwtUtils.refreshJtiMatches("jti-1", "jti-1"));
        assertFalse(JwtUtils.refreshJtiMatches("jti-1", "jti-2"), "轮换后旧令牌必须失效");
        assertFalse(JwtUtils.refreshJtiMatches("jti-1", null), "库里没有记录时不能放行");
        assertFalse(JwtUtils.refreshJtiMatches(null, "jti-1"));
        assertFalse(JwtUtils.refreshJtiMatches("jti-1", "  "));
        assertFalse(JwtUtils.refreshJtiMatches("", "jti-1"));
    }
}
