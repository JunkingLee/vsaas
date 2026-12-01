package com.vsaas.billing.pay;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** 支付宝电脑网站支付（alipay.trade.page.pay）：返回跳转 URL，回调走 RSA2 验签。 */
@Component
@ConditionalOnProperty(name = "vsaas.pay.provider", havingValue = "alipay")
public class AlipayGateway implements PaymentGateway {

    private final String appId;
    private final String privateKey;
    private final String alipayPublicKey;
    private final String notifyUrl;
    private final String returnUrl;
    private final String gateway;

    public AlipayGateway(@Value("${vsaas.pay.alipay.app-id:}") String appId,
                         @Value("${vsaas.pay.alipay.private-key:}") String privateKey,
                         @Value("${vsaas.pay.alipay.public-key:}") String alipayPublicKey,
                         @Value("${vsaas.pay.alipay.notify-url:}") String notifyUrl,
                         @Value("${vsaas.pay.alipay.return-url:}") String returnUrl,
                         @Value("${vsaas.pay.alipay.gateway:https://openapi.alipay.com/gateway.do}") String gateway) {
        if (appId.isBlank() || privateKey.isBlank() || alipayPublicKey.isBlank() || notifyUrl.isBlank()) {
            throw new IllegalStateException("支付宝配置不完整（app-id/private-key/public-key/notify-url），拒绝启动");
        }
        if (!notifyUrl.startsWith("https://")) {
            throw new IllegalStateException("支付宝 notify-url 必须是公网 https 地址");
        }
        this.appId = appId;
        this.privateKey = privateKey;
        this.alipayPublicKey = alipayPublicKey;
        this.notifyUrl = notifyUrl;
        this.returnUrl = returnUrl;
        this.gateway = gateway;
    }

    @Override
    public String provider() { return "alipay"; }

    @Override
    public PayCreateResult create(PayRequest req) {
        String biz = "{\"out_trade_no\":\"" + req.outTradeNo() + "\",\"total_amount\":\""
                + req.amount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                + "\",\"subject\":\"" + req.subject().replace("\"", "") + "\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}";
        Map<String, String> p = new LinkedHashMap<>();
        p.put("app_id", appId);
        p.put("method", "alipay.trade.page.pay");
        p.put("format", "JSON");
        p.put("charset", "utf-8");
        p.put("sign_type", "RSA2");
        p.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        p.put("version", "1.0");
        p.put("notify_url", notifyUrl);
        if (!returnUrl.isBlank()) p.put("return_url", returnUrl);
        p.put("biz_content", biz);
        p.put("sign", AlipaySigner.sign(p, privateKey));
        StringBuilder url = new StringBuilder(gateway).append('?');
        boolean first = true;
        for (Map.Entry<String, String> e : p.entrySet()) {
            if (!first) url.append('&');
            first = false;
            url.append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        return new PayCreateResult("alipay", req.outTradeNo(), url.toString(), null);
    }

    @Override
    public PayNotify parseNotify(String rawBody, Map<String, String> headers) {
        Map<String, String> params = new LinkedHashMap<>();
        for (String kv : rawBody.split("&")) {
            int i = kv.indexOf('=');
            if (i <= 0) continue;
            params.put(URLDecoder.decode(kv.substring(0, i), StandardCharsets.UTF_8),
                    URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8));
        }
        if (!AlipaySigner.verify(params, alipayPublicKey)) {
            throw new PayVerifyException("支付宝回调验签失败");
        }
        if (!appId.equals(params.get("app_id"))) {
            throw new PayVerifyException("app_id 不匹配");
        }
        String status = params.getOrDefault("trade_status", "");
        boolean ok = "TRADE_SUCCESS".equals(status) || "TRADE_FINISHED".equals(status);
        return new PayNotify(params.get("out_trade_no"), params.get("trade_no"),
                params.get("total_amount") == null ? null : new BigDecimal(params.get("total_amount")), ok);
    }

    @Override
    public String successBody() { return "success"; }

    @Override
    public String failBody() { return "fail"; }
}
