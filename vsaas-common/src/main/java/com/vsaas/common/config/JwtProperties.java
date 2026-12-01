package com.vsaas.common.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * JWT 配置。密钥没有默认值：未配置或强度不足时，服务直接拒绝启动。
 */
@Data
@Component
@ConfigurationProperties(prefix = "vsaas.jwt")
public class JwtProperties {

    /** 历史版本中硬编码过的密钥，一律视为已泄露 */
    private static final Set<String> BURNED = Set.of(
            "vsaas-jwt-secret-key-2026-please-change-it-to-very-long-string-at-least-32-bytes",
            "change-me-long-random");

    private String secret;
    private String issuer = "vsaas";
    /** access token 有效期，默认 30 分钟 */
    private long accessExpireMs = 30L * 60 * 1000;
    /** refresh token 有效期，默认 7 天 */
    private long refreshExpireMs = 7L * 24 * 60 * 60 * 1000;

    @PostConstruct
    void validate() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("未配置 vsaas.jwt.secret（环境变量 VSAAS_JWT_SECRET），拒绝启动");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("vsaas.jwt.secret 至少 32 字节");
        }
        if (BURNED.contains(secret)) {
            throw new IllegalStateException("vsaas.jwt.secret 使用了已公开的示例密钥，请更换");
        }
    }
}
