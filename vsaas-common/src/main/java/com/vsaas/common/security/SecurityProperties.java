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
    /**
     * 无需 JWT 的路径（Ant 风格）。钩子/回调/WS 由各自机制鉴权。
     * 注意：/actuator/prometheus 会暴露业务指标，反向代理绝不能把它转发到公网
     * （docker/nginx/prod.conf 只转发 /api/* 与 /ws/，符合要求）。
     */
    private List<String> publicPaths = new ArrayList<>(List.of(
            "/api/auth/login", "/api/auth/refresh",
            // 自助注册、找回密码、验证码发送均为公开接口，各自做防刷与防枚举
            "/api/auth/sms/send", "/api/auth/password/reset", "/api/auth/register",
            "/api/srs/**", "/ws/**",
            "/api/billing/pay/notify/**",
            "/error", "/actuator/health/**", "/actuator/health", "/actuator/info",
            "/actuator/prometheus"));
    /** 服务间调用共享密钥（X-Internal-Secret），≥32 字节 */
    private String internalSecret;
    /** 平台运营租户 ID，只有该租户内的 PLATFORM_ADMIN 角色生效 */
    private long platformTenantId = 1L;
}
