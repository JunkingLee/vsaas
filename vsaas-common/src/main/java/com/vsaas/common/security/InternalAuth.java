package com.vsaas.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** 构造服务间调用请求头，并在启动时校验所有关键密钥。 */
@Component
public class InternalAuth {

    private final String secret;

    public InternalAuth(SecurityProperties props,
                        @Value("${vsaas.hook.secret:}") String hookSecret,
                        @Value("${vsaas.hook.auth-enabled:true}") boolean hookAuth) {
        this.secret = props.getInternalSecret();
        require("vsaas.security.internal-secret（VSAAS_INTERNAL_SECRET）", secret);
        if (hookAuth) require("vsaas.hook.secret（VSAAS_HOOK_SECRET）", hookSecret);
    }

    private static void require(String name, String v) {
        if (v == null || v.getBytes(StandardCharsets.UTF_8).length < 16 || v.startsWith("change-me")) {
            throw new IllegalStateException("未配置或强度不足: " + name + "，拒绝启动");
        }
    }

    public HttpHeaders headers(Long tenantId) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set(AuthFilter.INTERNAL_HEADER, secret);
        h.set("X-Tenant-Id", String.valueOf(tenantId));
        return h;
    }
}
