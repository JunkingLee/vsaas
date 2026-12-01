package com.vsaas.common.security;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 保护 /api/srs/**（SRS 回调）。默认开启且 fail-closed：未配置密钥返回 503。
 * SRS 的 http_hooks 不能自定义请求头，所以同时支持 ?secret= 查询参数；
 * 该路径只应暴露在内网，网关/Nginx 不得转发到公网。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class HookAuthFilter implements Filter {

    @Value("${vsaas.hook.secret:}")
    private String hookSecret;

    @Value("${vsaas.hook.auth-enabled:true}")
    private boolean authEnabled;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String path = req.getRequestURI();
        if (path != null && path.startsWith("/api/srs") && authEnabled) {
            HttpServletResponse res = (HttpServletResponse) response;
            if (!StringUtils.hasText(hookSecret)) {
                res.sendError(503, "Hook secret not configured");
                return;
            }
            String provided = req.getHeader("X-Hook-Secret");
            if (provided == null) provided = req.getParameter("secret");
            if (provided == null || !MessageDigest.isEqual(
                    hookSecret.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8))) {
                res.sendError(401, "Invalid hook secret");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
