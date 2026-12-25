package com.vsaas.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.vsaas.auth.dto.ResetPasswordRequest;
import com.vsaas.auth.entity.SysUser;
import com.vsaas.auth.mapper.SysUserMapper;
import com.vsaas.auth.service.BlacklistService;
import com.vsaas.auth.service.LoginAttemptService;
import com.vsaas.auth.service.SmsCodeService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.AuthPrincipal;
import com.vsaas.common.security.JwtUtils;
import com.vsaas.common.security.PasswordPolicy;
import com.vsaas.common.security.SecurityProperties;
import com.vsaas.common.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String DUMMY_HASH = new BCryptPasswordEncoder(10).encode("dummy-password-for-timing");

    private final SysUserMapper sysUserMapper;
    private final JwtUtils jwtUtils;
    private final JdbcTemplate jdbc;
    private final LoginAttemptService attempts;
    private final BlacklistService blacklist;
    private final SecurityProperties securityProps;
    private final SmsCodeService smsCodeService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    @Value("${vsaas.security.trust-proxy:false}")
    private boolean trustProxy;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest req, HttpServletRequest http) {
        if (isBlank(req.getUsername()) || isBlank(req.getPassword())) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        String username = req.getUsername().trim();
        String ip = clientIp(http);
        if (attempts.isLocked(username, ip)) {
            throw new BusinessException(429, "登录失败次数过多，请 15 分钟后再试");
        }
        blacklist.assertNotBlocked(username, null, ip);
        SysUser user = findUser(req.getTenantCode(), username);
        boolean ok = passwordEncoder.matches(req.getPassword(), user != null ? user.getPassword() : DUMMY_HASH)
                && user != null;
        if (!ok) {
            attempts.recordFailure(username, ip);
            log.warn("login failed username={} ip={}", username, ip);
            throw new BusinessException(401, "用户名或密码错误");
        }
        requireActive(user);
        attempts.recordSuccess(username);
        log.info("login ok userId={} tenantId={}", user.getId(), user.getTenantId());
        return Result.success(buildTokenData(user));
    }

    @PostMapping("/login/sms")
    public Result<Map<String, Object>> loginBySms(@RequestBody SmsLoginRequest req, HttpServletRequest http) {
        if (isBlank(req.getPhone()) || isBlank(req.getCode())) {
            throw new BusinessException(400, "手机号和验证码不能为空");
        }
        String phone = req.getPhone().trim();
        String ip = clientIp(http);
        blacklist.assertNotBlocked(null, phone, ip);
        if (attempts.isLocked("sms:" + phone, ip)) {
            throw new BusinessException(429, "登录失败次数过多，请 15 分钟后再试");
        }
        boolean ok = smsCodeService.verify(phone, SmsCodeService.PURPOSE_LOGIN, req.getCode().trim());
        if (!ok) {
            attempts.recordFailure("sms:" + phone, ip);
            throw new BusinessException(401, "验证码错误或已过期");
        }
        SysUser user = findUserByPhone(req.getTenantCode(), phone);
        if (user == null) {
            attempts.recordFailure("sms:" + phone, ip);
            throw new BusinessException(401, "验证码错误或已过期");
        }
        blacklist.assertNotBlocked(user.getUsername(), phone, ip);
        requireActive(user);
        attempts.recordSuccess("sms:" + phone);
        log.info("sms login ok userId={} tenantId={}", user.getId(), user.getTenantId());
        return Result.success(buildTokenData(user));
    }

    @PostMapping("/refresh")
    public Result<Map<String, Object>> refresh(@RequestBody RefreshRequest req) {
        if (isBlank(req.getRefreshToken())) {
            throw new BusinessException(401, "缺少 refreshToken");
        }
        Claims c;
        try {
            c = jwtUtils.parse(req.getRefreshToken());
        } catch (Exception e) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }
        if (!JwtUtils.TYPE_REFRESH.equals(c.get("typ", String.class))) {
            throw new BusinessException(401, "令牌类型错误");
        }
        SysUser user = sysUserMapper.selectById(((Number) c.get("user_id")).longValue());
        int tv = c.get("tv") == null ? 0 : ((Number) c.get("tv")).intValue();
        if (user == null || !Objects.equals(user.getStatus(), 1)
                || tv != Optional.ofNullable(user.getTokenVersion()).orElse(0)) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        if (!JwtUtils.refreshJtiMatches(c.getId(), user.getRefreshJti())) {
            log.warn("检测到 refresh token 重放，作废会话 userId={} tenantId={}", user.getId(), user.getTenantId());
            bumpTokenVersion(user.getId());
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        requireActive(user);
        return Result.success(buildTokenData(user));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        bumpTokenVersion(TenantContext.getUserId());
        return Result.success();
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        AuthPrincipal p = TenantContext.principal();
        SysUser user = sysUserMapper.selectById(p.userId());
        if (user == null) throw new BusinessException(401, "用户不存在");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("tenantId", user.getTenantId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("roles", p.roles());
        data.put("platformAdmin", p.platformAdmin());
        return Result.success(data);
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody ChangePasswordRequest req) {
        SysUser user = sysUserMapper.selectById(TenantContext.getUserId());
        if (user == null || !passwordEncoder.matches(String.valueOf(req.getOldPassword()), user.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        PasswordPolicy.check(req.getNewPassword());
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getPassword, passwordEncoder.encode(req.getNewPassword()))
                .setSql("token_version = COALESCE(token_version,0) + 1")
                .set(SysUser::getRefreshJti, null)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        return Result.success();
    }

    @PostMapping("/password/reset")
    @Transactional
    public Result<Void> resetPassword(@RequestBody ResetPasswordRequest req) {
        String phone = req.getPhone() == null ? "" : req.getPhone().trim();
        if (phone.isEmpty() || req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        boolean ok = smsCodeService.verify(phone, SmsCodeService.PURPOSE_RESET, req.getCode().trim());
        if (!ok) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        SysUser user = findUserByPhone(req.getTenantCode(), phone);
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        PasswordPolicy.check(req.getNewPassword());
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getPassword, passwordEncoder.encode(req.getNewPassword()))
                .setSql("token_version = COALESCE(token_version,0) + 1")
                .set(SysUser::getRefreshJti, null)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        log.info("密码已重置 userId={} tenantId={}", user.getId(), user.getTenantId());
        return Result.success();
    }

    private SysUser findUser(String tenantCode, String username) {
        if (!isBlank(tenantCode)) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM sys_tenant WHERE tenant_code = ?", Long.class, tenantCode.trim());
            if (ids.isEmpty()) return null;
            return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, ids.get(0)).eq(SysUser::getUsername, username).last("LIMIT 1"));
        }
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).last("LIMIT 2"));
        if (list.size() > 1) {
            throw new BusinessException(400, "存在同名账号，请填写租户编码");
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private SysUser findUserByPhone(String tenantCode, String phone) {
        if (!isBlank(tenantCode)) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM sys_tenant WHERE tenant_code = ?", Long.class, tenantCode.trim());
            if (ids.isEmpty()) return null;
            return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, ids.get(0)).eq(SysUser::getPhone, phone).last("LIMIT 1"));
        }
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, phone).last("LIMIT 2"));
        if (list.size() > 1) {
            throw new BusinessException(400, "该手机号绑定多个租户，请填写租户编码");
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private void requireActive(SysUser user) {
        if (!Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(403, "账号已被禁用");
        }
        List<Map<String, Object>> t = jdbc.queryForList(
                "SELECT status, expire_time FROM sys_tenant WHERE id = ?", user.getTenantId());
        if (t.isEmpty() || !Objects.equals(((Number) t.get(0).get("status")).intValue(), 1)) {
            throw new BusinessException(403, "租户已被停用");
        }
        Object exp = t.get(0).get("expire_time");
        if (exp instanceof java.sql.Timestamp ts && ts.toLocalDateTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(403, "租户服务已到期，请联系管理员续费");
        }
    }

    private Map<String, Object> buildTokenData(SysUser user) {
        Set<String> roles = loadRoles(user);
        boolean platform = roles.remove(AuthPrincipal.ROLE_PLATFORM_ADMIN)
                && user.getTenantId() == securityProps.getPlatformTenantId();
        String access = jwtUtils.generateAccessToken(user.getId(), user.getTenantId(), user.getUsername(), roles, platform);
        String jti = UUID.randomUUID().toString();
        String refresh = jwtUtils.generateRefreshToken(user.getId(), user.getTenantId(),
                Optional.ofNullable(user.getTokenVersion()).orElse(0), jti);
        jdbc.update("UPDATE sys_user SET refresh_jti = ?, updated_at = ? WHERE id = ?",
                jti, LocalDateTime.now(), user.getId());
        user.setRefreshJti(jti);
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
        return data;
    }

    private Set<String> loadRoles(SysUser user) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT r.role_code FROM sys_user_role ur JOIN sys_role r ON r.id = ur.role_id WHERE ur.user_id = ? AND r.tenant_id = ? AND r.status = 1",
                String.class, user.getId(), user.getTenantId()));
    }

    private void bumpTokenVersion(Long userId) {
        jdbc.update("UPDATE sys_user SET token_version = COALESCE(token_version,0) + 1, refresh_jti = NULL, updated_at = ? WHERE id = ?", LocalDateTime.now(), userId);
    }

    private String clientIp(HttpServletRequest req) {
        if (trustProxy) {
            String xff = req.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    @Data
    public static class SmsLoginRequest {
        private String phone;
        private String code;
        private String tenantCode;
    }

    @Data
    public static class LoginRequest {
        private String tenantCode;
        private String username;
        private String password;
    }

    @Data
    public static class RefreshRequest {
        private String refreshToken;
    }

    @Data
    public static class ChangePasswordRequest {
        private String oldPassword;
        private String newPassword;
    }
}
