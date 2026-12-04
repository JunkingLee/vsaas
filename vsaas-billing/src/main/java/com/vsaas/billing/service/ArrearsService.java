package com.vsaas.billing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.billing.entity.BillingBill;
import com.vsaas.billing.mapper.BillingBillMapper;
import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArrearsService {

    private final BillingBillMapper billMapper;

    @Value("${vsaas.billing.overdue-days:15}")
    private int overdueDays;

    @Value("${vsaas.billing.arrears-enforce:true}")
    private boolean arrearsEnforce;

    /** 查询失败必须 fail-closed：欠费管控依赖这里的结论，吞掉异常等于给所有租户放行 */
    public Map<String, Object> status(Long tenantId) {
        List<BillingBill> unpaid;
        try {
            unpaid = billMapper.selectList(
                    new LambdaQueryWrapper<BillingBill>()
                            .eq(BillingBill::getTenantId, tenantId)
                            .eq(BillingBill::getStatus, 0)
                            .lt(BillingBill::getCreatedAt, LocalDateTime.now().minusDays(overdueDays))
            );
        } catch (Exception e) {
            log.error("查询欠费状态失败 tenantId={}", tenantId, e);
            throw new BusinessException(503, "欠费状态查询失败，请稍后重试");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("inArrears", !unpaid.isEmpty());
        map.put("overdueBillCount", unpaid.size());
        map.put("overdueDays", overdueDays);
        map.put("enforce", arrearsEnforce);
        return map;
    }

    public boolean inArrears(Long tenantId) {
        return Boolean.TRUE.equals(status(tenantId).get("inArrears"));
    }

    public void checkOrThrow(Long tenantId) {
        if (!arrearsEnforce) return;
        if (inArrears(tenantId)) {
            throw new BusinessException(402, "账户存在逾期未付账单，请先结清后再操作");
        }
    }
}
