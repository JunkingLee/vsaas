package com.vsaas.device.service;

import com.vsaas.common.core.BusinessException;
import com.vsaas.device.mapper.DeviceChannelMapper;
import com.vsaas.device.mapper.DeviceInfoMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuotaServiceTest {

    static class FakeJdbc extends JdbcTemplate {
        Function<String, Object> handler;

        @Override
        @SuppressWarnings("unchecked")
        public <T> T query(String sql, ResultSetExtractor<T> rse, Object... args) {
            return (T) handler.apply(sql);
        }
    }

    private QuotaService service(FakeJdbc jdbc, long channels, long devices) {
        DeviceChannelMapper channelMapper = mock(DeviceChannelMapper.class);
        DeviceInfoMapper deviceMapper = mock(DeviceInfoMapper.class);
        when(channelMapper.selectCount(any())).thenReturn(channels);
        when(deviceMapper.selectCount(any())).thenReturn(devices);
        QuotaService svc = new QuotaService(deviceMapper, channelMapper, jdbc);
        ReflectionTestUtils.setField(svc, "defaultMaxChannels", 100);
        ReflectionTestUtils.setField(svc, "overdueDays", 15);
        return svc;
    }

    @Test
    void withinQuotaPasses() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> sql.contains("billing_tenant_package") ? 50 : 0;
        assertDoesNotThrow(() -> service(jdbc, 10, 10).checkCanAddDevice(1L));
    }

    @Test
    void quotaExceededRejected() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> sql.contains("billing_tenant_package") ? 10 : 0;
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(jdbc, 10, 3).checkCanAddChannel(1L));
        assertEquals(403, ex.getCode());
    }

    @Test
    void noPackageFallsBackToConfiguredDefault() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> sql.contains("billing_tenant_package") ? null : 0;
        assertDoesNotThrow(() -> service(jdbc, 99, 99).checkCanAddDevice(1L));
        assertThrows(BusinessException.class, () -> service(jdbc, 100, 1).checkCanAddDevice(1L));
    }

    @Test
    void overdueBillsBlock() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> sql.contains("billing_tenant_package") ? 50 : 2;
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(jdbc, 1, 1).checkCanAddDevice(1L));
        assertEquals(402, ex.getCode());
    }

    @Test
    void quotaQueryFailureFailsClosed() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> {
            throw new RuntimeException("db down");
        };
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(jdbc, 1, 1).checkCanAddDevice(1L));
        assertEquals(503, ex.getCode(), "查询失败不能被当成配额充足");
    }

    @Test
    void arrearsQueryFailureFailsClosed() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> {
            if (sql.contains("billing_bill")) {
                throw new RuntimeException("db down");
            }
            return 50;
        };
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(jdbc, 1, 1).checkCanAddDevice(1L));
        assertEquals(503, ex.getCode(), "欠费查询失败不能被当成无欠费");
    }
}
