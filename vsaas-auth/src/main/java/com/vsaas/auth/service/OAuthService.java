package com.vsaas.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.auth.entity.SysUser;
import com.vsaas.auth.mapper.SysUserMapper;
import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class OAuthService {

    public static final String PROVIDER_MOCK = "mock";
    public static final String PROVIDER_WECHAT = "wechat";
    public static final String PROVIDER_ALIPAY = "alipay";
    public static final String PROVIDER_DINGTALK = "dingtalk";

    private final JdbcTemplate jdbc;
    private final SysUserMapper sysUserMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    @Value("${vsaas.oauth.enabled:true}")
    private boolean enabled;

    @Value("${vsaas.oauth.default-tenant-id:1}")
    private long defaultTenantId;

    @Value("${vsaas.oauth.wechat.app-id:}")
    private String wechatAppId;

    @Value("${vsaas.oauth.wechat.app-secret:}")
    private String wechatAppSecret;

    public boolean isEnabled() { return enabled; }

    public List<String> supportedProviders() {
        List<String> list = new ArrayList<>();
        list.add(PROVIDER_MOCK);
        if (wechatAppId != null && !wechatAppId.isBlank()) list.add(PROVIDER_WECHAT);
        list.add(PROVIDER_ALIPAY);
        list.add(PROVIDER_DINGTALK);
        return list;
    }

    @Transactional
    public SysUser loginOrRegister(String provider, String code, String tenantCode) {
        if (!enabled) throw new BusinessException(503, "第三方登录未开启");
        String p = normalizeProvider(provider);
        OAuthProfile profile = exchangeCode(p, code);
        Long tenantId = resolveTenantId(tenantCode);

        List<Map<String, Object>> binds = jdbc.queryForList(
                "SELECT user_id FROM auth_oauth_binding WHERE provider = ? AND open_id = ? LIMIT 1", p, profile.openId());
        if (!binds.isEmpty()) {
            Long userId = ((Number) binds.get(0).get("user_id")).longValue();
            SysUser user = sysUserMapper.selectById(userId);
            if (user == null || !Objects.equals(user.getStatus(), 1)) {
                throw new BusinessException(401, "绑定账号不可用");
            }
            return user;
        }

        String username = p + "_" + profile.openId();
        if (username.length() > 64) username = username.substring(0, 64);
        SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId).eq(SysUser::getUsername, username).last("LIMIT 1"));
        SysUser user = exists;
        if (user == null) {
            user = new SysUser();
            user.setTenantId(tenantId);
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setRealName(profile.nickname() != null ? profile.nickname() : username);
            user.setStatus(1);
            user.setTokenVersion(0);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            sysUserMapper.insert(user);
        }
        jdbc.update(
                "INSERT INTO auth_oauth_binding(tenant_id, user_id, provider, open_id, union_id, nickname, avatar_url, created_at, updated_at) "
                        + "VALUES (?,?,?,?,?,?,?,?,?) ON CONFLICT (provider, open_id) DO UPDATE SET user_id = EXCLUDED.user_id, updated_at = EXCLUDED.updated_at",
                tenantId, user.getId(), p, profile.openId(), profile.unionId(),
                profile.nickname(), profile.avatarUrl(), LocalDateTime.now(), LocalDateTime.now());
        return user;
    }

    private OAuthProfile exchangeCode(String provider, String code) {
        if (code == null || code.isBlank()) throw new BusinessException(400, "缺少授权码");
        return switch (provider) {
            case PROVIDER_MOCK -> new OAuthProfile(code.trim(), null, "Mock用户", null);
            case PROVIDER_WECHAT -> {
                if (wechatAppId == null || wechatAppId.isBlank() || wechatAppSecret == null || wechatAppSecret.isBlank()) {
                    throw new BusinessException(501, "微信登录未配置 vsaas.oauth.wechat.app-id / app-secret");
                }
                throw new BusinessException(501, "微信登录已预留配置项，请接入官方 OAuth 换票后启用");
            }
            case PROVIDER_ALIPAY, PROVIDER_DINGTALK -> throw new BusinessException(501,
                    provider + " 登录待配置 AppId/Secret 后实现换票，当前仅提供接口骨架");
            default -> throw new BusinessException(400, "不支持的第三方平台");
        };
    }

    private Long resolveTenantId(String tenantCode) {
        if (tenantCode != null && !tenantCode.isBlank()) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM sys_tenant WHERE tenant_code = ?", Long.class, tenantCode.trim());
            if (ids.isEmpty()) throw new BusinessException(400, "租户不存在");
            return ids.get(0);
        }
        return defaultTenantId;
    }

    private String normalizeProvider(String provider) {
        if (provider == null || provider.isBlank()) throw new BusinessException(400, "缺少 provider");
        return provider.trim().toLowerCase();
    }

    public record OAuthProfile(String openId, String unionId, String nickname, String avatarUrl) {}
}
