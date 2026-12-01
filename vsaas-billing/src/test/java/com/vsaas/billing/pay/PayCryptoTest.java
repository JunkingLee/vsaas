package com.vsaas.billing.pay;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PayCryptoTest {

    static KeyPair pair;
    static String privB64;
    static String pubB64;

    @BeforeAll
    static void keys() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        pair = g.generateKeyPair();
        privB64 = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        pubB64 = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
    }

    private Map<String, String> alipayNotify() {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("app_id", "2021000000000001");
        p.put("out_trade_no", "VS20261130A1");
        p.put("trade_no", "2026113022001");
        p.put("trade_status", "TRADE_SUCCESS");
        p.put("total_amount", "99.00");
        // 支付宝回调的签名串不含 sign / sign_type：先签名，再补上这两个字段
        String sign = AlipaySigner.sign(p, privB64);
        p.put("sign_type", "RSA2");
        p.put("sign", sign);
        return p;
    }

    @Test
    void alipayVerifyAccepts() {
        assertTrue(AlipaySigner.verify(alipayNotify(), pubB64));
    }

    @Test
    void alipayVerifyRejectsTamperedAmount() {
        Map<String, String> p = alipayNotify();
        p.put("total_amount", "0.01");
        assertFalse(AlipaySigner.verify(p, pubB64), "金额被篡改必须验签失败");
    }

    @Test
    void alipayVerifyRejectsMissingSignAndWrongKey() throws Exception {
        Map<String, String> p = alipayNotify();
        p.remove("sign");
        assertFalse(AlipaySigner.verify(p, pubB64));
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        String other = Base64.getEncoder().encodeToString(g.generateKeyPair().getPublic().getEncoded());
        assertFalse(AlipaySigner.verify(alipayNotify(), other));
    }

    @Test
    void wechatNotifyVerify() throws Exception {
        String body = "{\"id\":\"1\"}";
        long now = System.currentTimeMillis() / 1000;
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(pair.getPrivate());
        s.update((now + "\n" + "abc" + "\n" + body + "\n").getBytes(StandardCharsets.UTF_8));
        String sig = Base64.getEncoder().encodeToString(s.sign());
        assertTrue(WechatPayCrypto.verifyNotify(String.valueOf(now), "abc", body, sig, pubB64, now));
        assertFalse(WechatPayCrypto.verifyNotify(String.valueOf(now), "abc", body + " ", sig, pubB64, now), "报文被改动");
        assertFalse(WechatPayCrypto.verifyNotify(String.valueOf(now), "abc", body, sig, pubB64, now + 3600), "过期时间戳防重放");
    }

    @Test
    void wechatDecryptRoundTrip() throws Exception {
        String key = "0123456789abcdef0123456789abcdef";
        String nonce = "123456789012";
        String plain = "{\"out_trade_no\":\"VS1\",\"trade_state\":\"SUCCESS\"}";
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key.getBytes(), "AES"), new GCMParameterSpec(128, nonce.getBytes()));
        c.updateAAD("transaction".getBytes());
        String ct = Base64.getEncoder().encodeToString(c.doFinal(plain.getBytes(StandardCharsets.UTF_8)));
        assertEquals(plain, WechatPayCrypto.decrypt(key, nonce, "transaction", ct));
        assertThrows(PaymentGateway.PayVerifyException.class, () -> WechatPayCrypto.decrypt(key, nonce, "wrong-aad", ct));
    }

    @Test
    void mockGatewayRefusesProd() {
        assertThrows(IllegalStateException.class, () -> new MockPaymentGateway("prod"));
        assertDoesNotThrow(() -> new MockPaymentGateway("dev"));
    }
}
