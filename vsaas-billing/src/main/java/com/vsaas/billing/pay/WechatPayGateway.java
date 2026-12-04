package com.vsaas.billing.pay;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/** 微信支付 v3 Native 扫码支付（公钥模式）：下单、回调验签与解密。需要用商户沙箱/真实商户联调。 */
@Component
@ConditionalOnProperty(name = "vsaas.pay.provider", havingValue = "wechat")
public class WechatPayGateway implements PaymentGateway {

    private static final String NATIVE_PATH = "/v3/pay/transactions/native";

    private final String appId;
    private final String mchId;
    private final String serialNo;
    private final String merchantPrivateKey;
    private final String wechatPublicKey;
    private final String apiV3Key;
    private final String notifyUrl;
    private final String baseUrl;
    private final ObjectMapper mapper = new ObjectMapper();
    /** 由 com.vsaas.common.config.RestClientConfig 提供，带连接/读取超时 */
    private final RestTemplate rest;

    public WechatPayGateway(@Value("${vsaas.pay.wechat.app-id:}") String appId,
                            @Value("${vsaas.pay.wechat.mch-id:}") String mchId,
                            @Value("${vsaas.pay.wechat.serial-no:}") String serialNo,
                            @Value("${vsaas.pay.wechat.private-key:}") String merchantPrivateKey,
                            @Value("${vsaas.pay.wechat.public-key:}") String wechatPublicKey,
                            @Value("${vsaas.pay.wechat.api-v3-key:}") String apiV3Key,
                            @Value("${vsaas.pay.wechat.notify-url:}") String notifyUrl,
                            @Value("${vsaas.pay.wechat.base-url:https://api.mch.weixin.qq.com}") String baseUrl,
                            RestTemplate rest) {
        if (appId.isBlank() || mchId.isBlank() || serialNo.isBlank() || merchantPrivateKey.isBlank()
                || wechatPublicKey.isBlank() || apiV3Key.length() != 32 || notifyUrl.isBlank()) {
            throw new IllegalStateException("微信支付配置不完整（app-id/mch-id/serial-no/private-key/public-key/32位api-v3-key/notify-url），拒绝启动");
        }
        if (!notifyUrl.startsWith("https://")) {
            throw new IllegalStateException("微信支付 notify-url 必须是公网 https 地址");
        }
        this.appId = appId;
        this.mchId = mchId;
        this.serialNo = serialNo;
        this.merchantPrivateKey = merchantPrivateKey;
        this.wechatPublicKey = wechatPublicKey;
        this.apiV3Key = apiV3Key;
        this.notifyUrl = notifyUrl;
        this.baseUrl = baseUrl;
        this.rest = rest;
    }

    @Override
    public String provider() { return "wechat"; }

    @Override
    public PayCreateResult create(PayRequest req) {
        try {
            long cents = req.amount().movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
            String body = mapper.writeValueAsString(Map.of(
                    "appid", appId, "mchid", mchId, "description", req.subject(),
                    "out_trade_no", req.outTradeNo(), "notify_url", notifyUrl,
                    "amount", Map.of("total", cents, "currency", "CNY")));
            long ts = System.currentTimeMillis() / 1000;
            String nonce = UUID.randomUUID().toString().replace("-", "");
            String sig = WechatPayCrypto.signRequest("POST", NATIVE_PATH, ts, nonce, body, merchantPrivateKey);
            HttpHeaders h = new HttpHeaders();
            h.setContentType(MediaType.APPLICATION_JSON);
            h.set("Accept", "application/json");
            h.set("Authorization", "WECHATPAY2-SHA256-RSA2048 mchid=\"" + mchId + "\",nonce_str=\"" + nonce
                    + "\",signature=\"" + sig + "\",timestamp=\"" + ts + "\",serial_no=\"" + serialNo + "\"");
            String resp = rest.postForObject(baseUrl + NATIVE_PATH, new HttpEntity<>(body, h), String.class);
            String codeUrl = mapper.readTree(resp).path("code_url").asText(null);
            if (codeUrl == null) throw new IllegalStateException("微信下单未返回 code_url");
            return new PayCreateResult("wechat", req.outTradeNo(), null, codeUrl);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("微信下单失败", e);
        }
    }

    @Override
    public PayNotify parseNotify(String rawBody, Map<String, String> headers) {
        String ts = headers.get("wechatpay-timestamp");
        String nonce = headers.get("wechatpay-nonce");
        String sig = headers.get("wechatpay-signature");
        if (ts == null || nonce == null || sig == null
                || !WechatPayCrypto.verifyNotify(ts, nonce, rawBody, sig, wechatPublicKey, System.currentTimeMillis() / 1000)) {
            throw new PayVerifyException("微信回调验签失败");
        }
        try {
            JsonNode res = mapper.readTree(rawBody).path("resource");
            String plain = WechatPayCrypto.decrypt(apiV3Key, res.path("nonce").asText(),
                    res.path("associated_data").asText(null), res.path("ciphertext").asText());
            JsonNode d = mapper.readTree(plain);
            if (!mchId.equals(d.path("mchid").asText())) throw new PayVerifyException("mchid 不匹配");
            BigDecimal amount = BigDecimal.valueOf(d.path("amount").path("total").asLong()).movePointLeft(2);
            return new PayNotify(d.path("out_trade_no").asText(), d.path("transaction_id").asText(),
                    amount, "SUCCESS".equals(d.path("trade_state").asText()));
        } catch (PayVerifyException e) {
            throw e;
        } catch (Exception e) {
            throw new PayVerifyException("微信回调报文解析失败", e);
        }
    }

    @Override
    public String successBody() { return "{\"code\":\"SUCCESS\",\"message\":\"成功\"}"; }

    @Override
    public String failBody() { return "{\"code\":\"FAIL\",\"message\":\"失败\"}"; }
}
