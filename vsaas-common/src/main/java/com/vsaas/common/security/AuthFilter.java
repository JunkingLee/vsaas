package com.vsaas.common.security;

import com.vsaas.common.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/**
 * 每个业务服务自己校验 JWT（纵深防御）。
 * 请求头中的 X-Tenant-Id / X-User-Id 一律忽略，身份只来自：
 * 1) 校验通过的 access token；2) 持有内部密钥的服务间调用。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class AuthFilter extends OncePerRequestFilter {

    public static final String INTERNAL_HEADER = "X-Internal-Secret";

    private final JwtUtils jwtUtils;
    private final SecurityProperties props;
    private final AntPathMatcher matcher = new AntPathMatcher();

    public AuthFilter(JwtUtils jwtUtils, SecurityProperties props) {
        this.jwtUtils = jwtUtils;
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true;
        String path = request.getRequestURI();
        return props.getPublicPaths().stream().anyMatch(p -> matcher.match(p, path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        try {
            AuthPrincipal principal = resolve(req);
            if (principal == null) {
                deny(res, 401, "未登录或登录已过期");
                return;
            }
            TenantContext.set(principal);
            chain.doFilter(req, res);
        } finally {
            TenantContext.clear();
        }
    }

    private AuthPrincipal resolve(HttpServletRequest req) {
        String internal = req.getHeader(INTERNAL_HEADER);
        if (internal != null) {
            return resolveInternal(req, internal);
        }
        String auth = req.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) return null;
        try {
            return jwtUtils.toPrincipal(auth.substring(7));
        } catch (Exception e) {
            log.debug("JWT 校验失败: {}", e.getMessage());
            return null;
        }
    }

    /** 服务间调用：凭内部密钥可声明租户，仅限内网使用，网关必须剥离该请求头 */
    private AuthPrincipal resolveInternal(HttpServletRequest req, String provided) {
        String expected = props.getInternalSecret();
        if (expected == null || expected.isBlank() || !constantTimeEquals(expected, provided)) {
            return null;
        }
        try {
            String t = req.getHeader("X-Tenant-Id");
            if (t == null || t.isBlank()) return null;
            return new AuthPrincipal(0L, Long.valueOf(t), "internal", Set.of("INTERNAL"), false, true);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    static void deny(HttpServletResponse res, int status, String msg) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"code\":" + status + ",\"msg\":\"" + msg + "\",\"data\":null}");
    }
}
