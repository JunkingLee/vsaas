package com.vsaas.common.security;

import java.util.Set;

/** 已认证主体，来源于校验通过的 JWT 或内部调用凭证 */
public record AuthPrincipal(Long userId, Long tenantId, String username, Set<String> roles,
                            boolean platformAdmin, boolean internal) {

    public static final String ROLE_PLATFORM_ADMIN = "PLATFORM_ADMIN";
    public static final String ROLE_TENANT_ADMIN = "TENANT_ADMIN";
    public static final String ROLE_OPERATOR = "OPERATOR";
    public static final String ROLE_VIEWER = "VIEWER";

    public boolean hasAnyRole(String... required) {
        if (platformAdmin) return true;
        for (String r : required) {
            if (roles.contains(r)) return true;
        }
        return false;
    }
}
