package com.vsaas.common.tenant;

import com.vsaas.common.security.AuthPrincipal;

/** 请求级身份上下文。只由 AuthFilter 写入，业务代码只读。 */
public class TenantContext {
    private static final ThreadLocal<AuthPrincipal> PRINCIPAL = new ThreadLocal<>();

    public static void set(AuthPrincipal p) { PRINCIPAL.set(p); }

    public static AuthPrincipal principal() { return PRINCIPAL.get(); }

    public static Long getTenantId() {
        AuthPrincipal p = PRINCIPAL.get();
        return p == null ? null : p.tenantId();
    }

    public static Long getUserId() {
        AuthPrincipal p = PRINCIPAL.get();
        return p == null ? null : p.userId();
    }

    public static boolean isPlatformAdmin() {
        AuthPrincipal p = PRINCIPAL.get();
        return p != null && p.platformAdmin();
    }

    public static void clear() { PRINCIPAL.remove(); }
}
