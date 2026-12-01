package com.vsaas.billing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 支付单：一张账单可对应多次支付尝试，out_trade_no 全局唯一，用于回调幂等 */
@Data
@TableName("billing_pay_order")
public class BillingPayOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long billId;
    private String outTradeNo;
    private String provider;
    private BigDecimal amount;
    /** 0 待支付 1 已支付 2 已关闭 */
    private Integer status;
    private String tradeNo;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
