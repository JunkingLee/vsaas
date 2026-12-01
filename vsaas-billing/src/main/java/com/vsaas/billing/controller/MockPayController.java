package com.vsaas.billing.controller;

import com.vsaas.billing.pay.PaymentGateway.PayNotify;
import com.vsaas.billing.service.PayService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.RequireRole;
import com.vsaas.common.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 模拟支付确认：仅在 provider=mock（开发/演示）时才存在，生产环境该 Bean 根本不会创建。 */
@RestController
@RequestMapping("/api/billing/pay/mock")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vsaas.pay.provider", havingValue = "mock")
public class MockPayController {

    private final PayService payService;

    @RequireRole("TENANT_ADMIN")
    @PostMapping("/confirm")
    public Result<Void> confirm(@RequestParam String outTradeNo) {
        var order = payService.findOrder(TenantContext.getTenantId(), outTradeNo);
        if (!payService.handleNotify(new PayNotify(order.getOutTradeNo(), "MOCK-" + order.getId(), order.getAmount(), true))) {
            throw new BusinessException(500, "模拟支付失败");
        }
        return Result.success();
    }
}
