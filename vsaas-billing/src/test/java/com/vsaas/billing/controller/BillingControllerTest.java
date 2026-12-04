package com.vsaas.billing.controller;

import com.vsaas.common.core.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class BillingControllerTest {

    @Test
    void pastMonthAllowed() {
        String past = YearMonth.now().minusMonths(1).toString();
        assertDoesNotThrow(() -> BillingController.checkMonthEnded(past));
    }

    @Test
    void currentMonthRejected() {
        String now = YearMonth.now().toString();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> BillingController.checkMonthEnded(now));
        assertEquals(400, ex.getCode());
    }

    @Test
    void futureMonthRejected() {
        String future = YearMonth.now().plusMonths(1).toString();
        assertThrows(BusinessException.class, () -> BillingController.checkMonthEnded(future));
    }
}
