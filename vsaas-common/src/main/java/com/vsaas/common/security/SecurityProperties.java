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
    private List<String> publicPaths = new ArrayList<>(List.of(
            "/api/auth/login", "/api/auth/login/sms", "/api/auth/refresh",
            "/api/auth/sms/send", "/api/auth/password/reset", "/api/auth/register",
            "/api/auth/oauth/**",
            "/api/srs/**", "/ws/**",
            "/api/billing/pay/notify/**",
            "/error", "/actuator/health/**", "/actuator/health", "/actuator/info",
            "/actuator/prometheus"));
    private String internalSecret;
    private long platformTenantId = 1L;
}
