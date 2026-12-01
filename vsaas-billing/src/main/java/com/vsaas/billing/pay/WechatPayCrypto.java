package com.vsaas.billing.pay;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** 微信支付 API v3 的签名、验签与回调资源解密（公钥模式）。 */
public final class WechatPayCrypto {

    private WechatPayCrypto() {}

    /** 请求签名串：方法\\nURL\\n时间戳\\n随机串\\n报文\\n */
    public static String signRequest(String method, String urlPath, long ts, String nonce, String body,
                                     String merchantPrivateKeyPem) {
        String msg = method + "\n" + urlPath + "\n" + ts + "\n" + nonce + "\n" + body + "\n";
        try {
            PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(strip(merchantPrivateKeyPem))));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(key);
            s.update(msg.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(s.sign());
        } catch (Exception e) {
            throw new IllegalStateException("微信支付签名失败", e);
        }
    }

    /** 回调验签：验签串 = 时间戳\\n随机串\\n原始报文\\n；同时拒绝 5 分钟之外的时间戳以防重放 */
    public static boolean verifyNotify(String timestamp, String nonce, String rawBody, String signatureB64,
                                       String wechatPublicKeyPem, long nowSeconds) {
        try {
            if (Math.abs(nowSeconds - Long.parseLong(timestamp)) > 300) return false;
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(
                    new X509EncodedKeySpec(Base64.getDecoder().decode(strip(wechatPublicKeyPem))));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(key);
            s.update((timestamp + "\n" + nonce + "\n" + rawBody + "\n").getBytes(StandardCharsets.UTF_8));
            return s.verify(Base64.getDecoder().decode(signatureB64));
        } catch (Exception e) {
            return false;
        }
    }

    /** AES-256-GCM 解密回调中的 resource.ciphertext */
    public static String decrypt(String apiV3Key, String nonce, String associatedData, String ciphertextB64) {
        try {
            byte[] key = apiV3Key.getBytes(StandardCharsets.UTF_8);
            if (key.length != 32) throw new IllegalArgumentException("apiV3Key 必须为 32 字节");
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, nonce.getBytes(StandardCharsets.UTF_8)));
            if (associatedData != null) c.updateAAD(associatedData.getBytes(StandardCharsets.UTF_8));
            return new String(c.doFinal(Base64.getDecoder().decode(ciphertextB64)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new PaymentGateway.PayVerifyException("微信回调解密失败", e);
        }
    }

    static String strip(String pem) {
        return pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
    }
}
