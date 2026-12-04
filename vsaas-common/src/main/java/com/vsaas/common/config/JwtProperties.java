package com.vsaas.common.config;

import com.vsaas.common.security.SecretGuard;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置。密钥没有默认值：未配置或强度不足时，服务直接拒绝启动。
 */
@Data
@Component
@ConfigurationProperties(prefix = "vsaas.jwt")
public class JwtProperties {

    private String secret;
    private String issuer = "vsaas";
    /** access token 有效期，默认 30 分钟 */
    private long accessExpireMs = 30L * 60 * 1000;
    /** refresh token 有效期，默认 7 天 */
    private long refreshExpireMs = 7L * 24 * 60 * 60 * 1000;

    @PostConstruct
    void validate() {
        SecretGuard.require("vsaas.jwt.secret（环境变量 VSAAS_JWT_SECRET）", secret, 32);
    }
}
