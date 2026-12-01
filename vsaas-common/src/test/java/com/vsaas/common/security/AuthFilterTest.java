package com.vsaas.common.security;

import com.vsaas.common.config.JwtProperties;
import com.vsaas.common.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AuthFilterTest {

    private JwtUtils jwt;
    private AuthFilter filter;

    @BeforeEach
    void setUp() {
        JwtProperties p = new JwtProperties();
        p.setSecret("unit-test-jwt-secret-unit-test-jwt-secret-0123456789");
        jwt = new JwtUtils(p);
        SecurityProperties sp = new SecurityProperties();
        sp.setInternalSecret("internal-secret-internal-secret-0123456789");
        filter = new AuthFilter(jwt, sp);
    }

    private MockHttpServletResponse run(MockHttpServletRequest req, AtomicReference<AuthPrincipal> seen) throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = (rq, rs) -> seen.set(TenantContext.principal());
        filter.doFilter(req, res, chain);
        return res;
    }

    private MockHttpServletRequest get(String uri) {
        MockHttpServletRequest r = new MockHttpServletRequest("GET", uri);
        r.setRequestURI(uri);
        return r;
    }

    @Test
    void headersAreIgnoredWithoutToken() throws Exception {
        MockHttpServletRequest req = get("/api/device/list");
        req.addHeader("X-Tenant-Id", "2");
        req.addHeader("X-User-Id", "1");
        AtomicReference<AuthPrincipal> seen = new AtomicReference<>();
        MockHttpServletResponse res = run(req, seen);
        assertEquals(401, res.getStatus());
        assertNull(seen.get());
    }

    @Test
    void tenantComesFromTokenNotFromHeader() throws Exception {
        String token = jwt.generateAccessToken(7L, 3L, "bob", List.of("OPERATOR"), false);
        MockHttpServletRequest req = get("/api/device/list");
        req.addHeader("Authorization", "Bearer " + token);
        req.addHeader("X-Tenant-Id", "999");
        AtomicReference<AuthPrincipal> seen = new AtomicReference<>();
        MockHttpServletResponse res = run(req, seen);
        assertEquals(200, res.getStatus());
        assertEquals(3L, seen.get().tenantId());
        assertEquals(7L, seen.get().userId());
        assertNull(TenantContext.principal(), "请求结束后必须清理上下文");
    }

    @Test
    void refreshTokenCannotCallBusinessApi() throws Exception {
        String refresh = jwt.generateRefreshToken(7L, 3L, 0);
        MockHttpServletRequest req = get("/api/device/list");
        req.addHeader("Authorization", "Bearer " + refresh);
        assertEquals(401, run(req, new AtomicReference<>()).getStatus());
    }

    @Test
    void forgedSignatureRejected() throws Exception {
        JwtProperties other = new JwtProperties();
        other.setSecret("another-secret-another-secret-another-secret-01");
        String forged = new JwtUtils(other).generateAccessToken(1L, 1L, "x", List.of(), true);
        MockHttpServletRequest req = get("/api/tenant/list");
        req.addHeader("Authorization", "Bearer " + forged);
        assertEquals(401, run(req, new AtomicReference<>()).getStatus());
    }

    @Test
    void publicPathSkipsAuth() throws Exception {
        AtomicReference<AuthPrincipal> seen = new AtomicReference<>();
        assertEquals(200, run(get("/api/auth/login"), seen).getStatus());
        assertEquals(200, run(get("/actuator/health"), seen).getStatus());
    }

    @Test
    void internalCallNeedsSecret() throws Exception {
        MockHttpServletRequest bad = get("/api/alarm/report");
        bad.addHeader("X-Internal-Secret", "wrong");
        bad.addHeader("X-Tenant-Id", "5");
        assertEquals(401, run(bad, new AtomicReference<>()).getStatus());

        MockHttpServletRequest ok = get("/api/alarm/report");
        ok.addHeader("X-Internal-Secret", "internal-secret-internal-secret-0123456789");
        ok.addHeader("X-Tenant-Id", "5");
        AtomicReference<AuthPrincipal> seen = new AtomicReference<>();
        assertEquals(200, run(ok, seen).getStatus());
        assertTrue(seen.get().internal());
        assertEquals(5L, seen.get().tenantId());
    }
}
