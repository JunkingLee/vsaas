package com.vsaas.billing.controller;

import com.vsaas.billing.entity.BillingPayOrder;
import com.vsaas.billing.pay.PaymentGateway;
import com.vsaas.billing.pay.PaymentGateway.PayCreateResult;
import com.vsaas.billing.service.PayService;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.RequireRole;
import com.vsaas.common.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/billing/pay")
@RequiredArgsConstructor
public class PaymentController {

    private final PayService payService;

    @RequireRole("TENANT_ADMIN")
    @PostMapping("/create/{billId}")
    public Result<PayCreateResult> create(@PathVariable Long billId) {
        return Result.success(payService.createPayment(TenantContext.getTenantId(), billId));
    }

    /** 前端支付后轮询订单状态 */
    @RequireRole("TENANT_ADMIN")
    @GetMapping("/order/{outTradeNo}")
    public Result<Map<String, Object>> order(@PathVariable String outTradeNo) {
        BillingPayOrder o = payService.findOrder(TenantContext.getTenantId(), outTradeNo);
        return Result.success(Map.of("outTradeNo", o.getOutTradeNo(), "status", o.getStatus(),
                "amount", o.getAmount(), "provider", o.getProvider()));
    }

    /**
     * 渠道异步通知（公开路径，不走 JWT）。安全性完全依赖渠道验签：
     * 必须使用原始报文验签，验签失败返回 400，不得泄露原因。
     */
    @PostMapping(value = "/notify/{provider}")
    public ResponseEntity<String> notify(@PathVariable String provider, @RequestBody String rawBody,
                                         HttpServletRequest request) {
        PaymentGateway g = payService.gateway();
        if (!g.provider().equals(provider)) {
            return ResponseEntity.badRequest().body("unsupported");
        }
        Map<String, String> headers = new HashMap<>();
        Collections.list(request.getHeaderNames()).forEach(h -> headers.put(h.toLowerCase(), request.getHeader(h)));
        try {
            boolean ok = payService.handleNotify(g.parseNotify(rawBody, headers));
            return ok ? ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(g.successBody())
                    : ResponseEntity.status(500).body(g.failBody());
        } catch (PaymentGateway.PayVerifyException e) {
            log.warn("支付回调验签失败 provider={} reason={}", provider, e.getMessage());
            return ResponseEntity.badRequest().body(g.failBody());
        }
    }
}
