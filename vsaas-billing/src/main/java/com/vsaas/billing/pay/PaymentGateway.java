package com.vsaas.billing.pay;

import java.math.BigDecimal;
import java.util.Map;

/** 支付渠道抽象。所有渠道的回调必须先验签，再返回解析结果；验签失败抛 PayVerifyException。 */
public interface PaymentGateway {

    String provider();

    PayCreateResult create(PayRequest req);

    /** @param rawBody 回调原始报文（不得先解析再重组，否则验签会失败）*/
    PayNotify parseNotify(String rawBody, Map<String, String> headers);

    /** 处理成功后返回给渠道的应答体 */
    String successBody();

    String failBody();

    record PayRequest(Long tenantId, Long billId, String outTradeNo, BigDecimal amount, String subject) {}

    record PayCreateResult(String provider, String outTradeNo, String payUrl, String codeUrl) {}

    record PayNotify(String outTradeNo, String tradeNo, BigDecimal amount, boolean success) {}

    class PayVerifyException extends RuntimeException {
        public PayVerifyException(String msg) { super(msg); }
        public PayVerifyException(String msg, Throwable t) { super(msg, t); }
    }
}
