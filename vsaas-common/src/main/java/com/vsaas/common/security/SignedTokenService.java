package com.vsaas.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;

/**
 * 短期签名令牌：base64url(subject).exp.sig，签名绑定用途(purpose)，
 * 播放令牌、推流令牌、WebSocket 票据互相不能混用。
 */
@Component
public class SignedTokenService {

    private final byte[] secret;

    public SignedTokenService(@Value("${vsaas.token.secret:}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("未配置 vsaas.token.secret（环境变量 VSAAS_TOKEN_SECRET，至少 32 字节），拒绝启动");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String sign(String purpose, String subject, long ttlSeconds) {
        long exp = System.currentTimeMillis() / 1000 + ttlSeconds;
        String b64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(subject.getBytes(StandardCharsets.UTF_8));
        return b64 + "." + exp + "." + mac(purpose + "|" + b64 + "|" + exp);
    }

    /** 校验通过返回 subject */
    public Optional<String> verify(String purpose, String token) {
        if (token == null) return Optional.empty();
        String[] parts = token.split("\\.");
        if (parts.length != 3) return Optional.empty();
        try {
            long exp = Long.parseLong(parts[1]);
            if (System.currentTimeMillis() / 1000 > exp) return Optional.empty();
            String expected = mac(purpose + "|" + parts[0] + "|" + exp);
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            return Optional.of(new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String mac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
