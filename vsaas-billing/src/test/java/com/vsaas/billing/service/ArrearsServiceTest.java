package com.vsaas.billing.service;

import com.vsaas.billing.mapper.BillingBillMapper;
import com.vsaas.common.core.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArrearsServiceTest {

    private ArrearsService service(BillingBillMapper mapper) {
        ArrearsService svc = new ArrearsService(mapper);
        ReflectionTestUtils.setField(svc, "overdueDays", 15);
        ReflectionTestUtils.setField(svc, "arrearsEnforce", true);
        return svc;
    }

    @Test
    void noOverdueBills() {
        BillingBillMapper mapper = mock(BillingBillMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of());
        assertFalse(service(mapper).inArrears(1L));
        assertDoesNotThrow(() -> service(mapper).checkOrThrow(1L));
    }

    @Test
    void overdueBillsBlock() {
        BillingBillMapper mapper = mock(BillingBillMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(new com.vsaas.billing.entity.BillingBill()));
        assertTrue(service(mapper).inArrears(1L));
        BusinessException ex = assertThrows(BusinessException.class, () -> service(mapper).checkOrThrow(1L));
        assertEquals(402, ex.getCode());
    }

    @Test
    void queryFailureFailsClosed() {
        BillingBillMapper mapper = mock(BillingBillMapper.class);
        when(mapper.selectList(any())).thenThrow(new RuntimeException("db down"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service(mapper).status(1L));
        assertEquals(503, ex.getCode(), "欠费查询失败不能被当成无欠费");
    }

    @Test
    void enforceDisabledSkipsCheck() {
        BillingBillMapper mapper = mock(BillingBillMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(new com.vsaas.billing.entity.BillingBill()));
        ArrearsService svc = service(mapper);
        ReflectionTestUtils.setField(svc, "arrearsEnforce", false);
        assertDoesNotThrow(() -> svc.checkOrThrow(1L));
    }
}
