package com.vsaas.common.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "vsaas.security")
public class SecurityProperties {
    /** 无需 JWT 的路径（Ant 风格）。钩子/回调/WS 由各自机制鉴权。 */
    private List<String> publicPaths = new ArrayList<>(List.of(
            "/api/auth/login", "/api/auth/refresh",
            "/api/srs/**", "/ws/**",
            "/api/billing/pay/notify/**",
            "/error", "/actuator/health/**", "/actuator/health", "/actuator/info"));
    /** 服务间调用共享密钥（X-Internal-Secret），≥32 字节 */
    private String internalSecret;
    /** 平台运营租户 ID，只有该租户内的 PLATFORM_ADMIN 角色生效 */
    private long platformTenantId = 1L;
}
