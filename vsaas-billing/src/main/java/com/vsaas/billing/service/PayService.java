package com.vsaas.billing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.billing.entity.BillingBill;
import com.vsaas.billing.entity.BillingPayOrder;
import com.vsaas.billing.mapper.BillingBillMapper;
import com.vsaas.billing.mapper.BillingPayOrderMapper;
import com.vsaas.billing.pay.PaymentGateway;
import com.vsaas.billing.pay.PaymentGateway.PayCreateResult;
import com.vsaas.billing.pay.PaymentGateway.PayNotify;
import com.vsaas.billing.pay.PaymentGateway.PayRequest;
import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayService {

    private final ObjectProvider<PaymentGateway> gatewayProvider;
    private final BillingBillMapper billMapper;
    private final BillingPayOrderMapper orderMapper;
    private final JdbcTemplate jdbc;

    public PaymentGateway gateway() {
        PaymentGateway g = gatewayProvider.getIfAvailable();
        if (g == null) {
            throw new BusinessException(503, "在线支付尚未开通，请联系平台");
        }
        return g;
    }

    @Transactional(rollbackFor = Exception.class)
    public PayCreateResult createPayment(Long tenantId, Long billId) {
        BillingBill bill = billMapper.selectById(billId);
        if (bill == null || !bill.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "账单不存在");
        }
        if (Integer.valueOf(1).equals(bill.getStatus())) {
            throw new BusinessException(400, "账单已支付");
        }
        if (bill.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            markBillPaid(bill.getId(), bill.getTotalAmount()); // 0 元账单无需走支付渠道
            return new PayCreateResult("none", null, null, null);
        }
        PaymentGateway g = gateway();
        BillingPayOrder order = new BillingPayOrder();
        order.setTenantId(tenantId);
        order.setBillId(billId);
        order.setOutTradeNo("VS" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setProvider(g.provider());
        order.setAmount(bill.getTotalAmount()); // 金额只取服务端账单，不接受前端传入
        order.setStatus(0);
        order.setCreatedAt(LocalDateTime.now());
        orderMapper.insert(order);
        return g.create(new PayRequest(tenantId, billId, order.getOutTradeNo(), order.getAmount(),
                "VSaaS 账单 " + bill.getBillNo()));
    }

    /** 渠道回调：验签 → 校验金额 → 原子置位，重复回调幂等。返回 true 表示可向渠道应答成功。 */
    @Transactional(rollbackFor = Exception.class)
    public boolean handleNotify(PayNotify n) {
        if (n.outTradeNo() == null) return false;
        BillingPayOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BillingPayOrder>()
                .eq(BillingPayOrder::getOutTradeNo, n.outTradeNo()));
        if (order == null) {
            log.warn("收到未知支付单回调 outTradeNo={}", n.outTradeNo());
            return false;
        }
        if (!n.success()) return true; // 非成功态无需处理，但不让渠道重试
        if (n.amount() == null || order.getAmount().compareTo(n.amount()) != 0) {
            log.error("支付金额不一致 outTradeNo={} expect={} got={}", n.outTradeNo(), order.getAmount(), n.amount());
            return false;
        }
        int rows = jdbc.update("UPDATE billing_pay_order SET status = 1, trade_no = ?, paid_at = NOW() "
                + "WHERE id = ? AND status = 0", n.tradeNo(), order.getId());
        if (rows == 1) {
            markBillPaid(order.getBillId(), order.getAmount());
            log.info("支付成功 outTradeNo={} billId={}", n.outTradeNo(), order.getBillId());
        }
        return true;
    }

    public BillingPayOrder findOrder(Long tenantId, String outTradeNo) {
        BillingPayOrder o = orderMapper.selectOne(new LambdaQueryWrapper<BillingPayOrder>()
                .eq(BillingPayOrder::getOutTradeNo, outTradeNo));
        if (o == null || !o.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "支付单不存在");
        }
        return o;
    }

    private void markBillPaid(Long billId, BigDecimal amount) {
        jdbc.update("UPDATE billing_bill SET status = 1, paid_amount = ? WHERE id = ? AND status = 0", amount, billId);
    }
}
