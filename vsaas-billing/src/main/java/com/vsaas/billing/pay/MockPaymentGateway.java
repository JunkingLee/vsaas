package com.vsaas.billing.pay;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 仅限开发/演示：必须显式配置 vsaas.pay.provider=mock，且 vsaas.env 不能是 prod，否则拒绝启动。 */
@Component
@ConditionalOnProperty(name = "vsaas.pay.provider", havingValue = "mock")
public class MockPaymentGateway implements PaymentGateway {

    public MockPaymentGateway(@Value("${vsaas.env:prod}") String env) {
        if ("prod".equalsIgnoreCase(env) || "production".equalsIgnoreCase(env)) {
            throw new IllegalStateException("生产环境禁止使用 mock 支付渠道（vsaas.pay.provider=mock）");
        }
    }

    @Override
    public String provider() { return "mock"; }

    @Override
    public PayCreateResult create(PayRequest req) {
        return new PayCreateResult("mock", req.outTradeNo(), "/api/billing/pay/mock/confirm?outTradeNo=" + req.outTradeNo(), null);
    }

    @Override
    public PayNotify parseNotify(String rawBody, Map<String, String> headers) {
        throw new PayVerifyException("mock 渠道不接受外部回调");
    }

    @Override
    public String successBody() { return "SUCCESS"; }

    @Override
    public String failBody() { return "FAIL"; }
}
