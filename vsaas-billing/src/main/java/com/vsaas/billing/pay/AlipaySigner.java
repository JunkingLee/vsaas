package com.vsaas.billing.pay;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

/** 支付宝开放平台 RSA2（SHA256withRSA）签名与验签，按官方「待签名字符串」规则实现。 */
public final class AlipaySigner {

    private AlipaySigner() {}

    /** 参数按 key 字典序排序，剔除 sign；空值不参与；sign_type 在回调验签时也要剔除 */
    static String signContent(Map<String, String> params, boolean excludeSignType) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : new TreeMap<>(params).entrySet()) {
            String k = e.getKey();
            String v = e.getValue();
            if ("sign".equals(k) || (excludeSignType && "sign_type".equals(k))) continue;
            if (v == null || v.isEmpty()) continue;
            if (sb.length() > 0) sb.append('&');
            sb.append(k).append('=').append(v);
        }
        return sb.toString();
    }

    public static String sign(Map<String, String> params, String privateKeyBase64) {
        try {
            PrivateKey key = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(stripPem(privateKeyBase64))));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(key);
            s.update(signContent(params, false).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(s.sign());
        } catch (Exception e) {
            throw new IllegalStateException("支付宝签名失败", e);
        }
    }

    /** 回调验签：用支付宝公钥校验 */
    public static boolean verify(Map<String, String> params, String alipayPublicKeyBase64) {
        String sign = params.get("sign");
        if (sign == null || sign.isEmpty()) return false;
        try {
            PublicKey key = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(stripPem(alipayPublicKeyBase64))));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(key);
            s.update(signContent(params, true).getBytes(StandardCharsets.UTF_8));
            return s.verify(Base64.getDecoder().decode(sign));
        } catch (Exception e) {
            return false;
        }
    }

    static String stripPem(String pem) {
        return pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
    }
}
