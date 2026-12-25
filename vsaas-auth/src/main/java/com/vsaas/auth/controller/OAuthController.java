package com.vsaas.auth.controller;

import com.vsaas.auth.entity.SysUser;
import com.vsaas.auth.service.BlacklistService;
import com.vsaas.auth.service.OAuthService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/auth/oauth")
@RequiredArgsConstructor
public class OAuthController {

    private final OAuthService oauthService;
    private final BlacklistService blacklist;
    private final JwtUtils jwtUtils;
    private final JdbcTemplate jdbc;

    @Value("${vsaas.security.trust-proxy:false}")
    private boolean trustProxy;

    @GetMapping("/providers")
    public Result<Map<String, Object>> providers() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enabled", oauthService.isEnabled());
        data.put("providers", oauthService.supportedProviders());
        return Result.success(data);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody OAuthLoginRequest req, HttpServletRequest http) {
        if (req.getProvider() == null || req.getProvider().isBlank()) {
            throw new BusinessException(400, "缺少 provider");
        }
        if (req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException(400, "缺少授权码 code");
        }
        String ip = clientIp(http);
        blacklist.assertNotBlocked(null, null, ip);
        SysUser user = oauthService.loginOrRegister(req.getProvider(), req.getCode(), req.getTenantCode());
        blacklist.assertNotBlocked(user.getUsername(), user.getPhone(), ip);
        if (!Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(401, "账号已禁用");
        }
        log.info("oauth login provider={} userId={}", req.getProvider(), user.getId());
        return Result.success(buildTokenData(user));
    }

    private Map<String, Object> buildTokenData(SysUser user) {
        Set<String> roles = new HashSet<>(jdbc.queryForList(
                "SELECT r.role_code FROM sys_user_role ur JOIN sys_role r ON r.id = ur.role_id WHERE ur.user_id = ? AND r.tenant_id = ? AND r.status = 1",
                String.class, user.getId(), user.getTenantId()));
        boolean platform = roles.contains("PLATFORM_ADMIN");
        String access = jwtUtils.generateAccessToken(user.getId(), user.getTenantId(), user.getUsername(), roles, platform);
        String jti = UUID.randomUUID().toString();
        String refresh = jwtUtils.generateRefreshToken(user.getId(), user.getTenantId(),
                Optional.ofNullable(user.getTokenVersion()).orElse(0), jti);
        jdbc.update("UPDATE sys_user SET refresh_jti = ?, updated_at = ? WHERE id = ?", jti, LocalDateTime.now(), user.getId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("accessToken", access);
        data.put("token", access);
        data.put("refreshToken", refresh);
        data.put("expiresIn", jwtUtils.accessTtlSeconds());
        data.put("userId", user.getId());
        data.put("tenantId", user.getTenantId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("roles", roles);
        data.put("platformAdmin", platform);
        data.put("loginType", "oauth");
        return data;
    }

    private String clientIp(HttpServletRequest req) {
        if (trustProxy) {
            String xff = req.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    @Data
    public static class OAuthLoginRequest {
        private String provider;
        private String code;
        private String tenantCode;
    }
}
