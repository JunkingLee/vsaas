package com.vsaas.device.service;

import com.vsaas.common.core.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class OrgScopeServiceTest {

    /** 记录 SQL 与绑定参数，避免 Mockito 对可变参数匹配带来的歧义 */
    static class FakeJdbc extends JdbcTemplate {
        String lastSql;
        Object[] lastArgs;
        Function<String, Object> handler;

        @Override
        @SuppressWarnings("unchecked")
        public <T> List<T> queryForList(String sql, Class<T> elementType, Object... args) {
            this.lastSql = sql;
            this.lastArgs = args;
            return (List<T>) handler.apply(sql);
        }

        @Override
        public <T> T query(String sql, ResultSetExtractor<T> rse, Object... args) {
            this.lastSql = sql;
            this.lastArgs = args;
            return null;
        }
    }

    private OrgScopeService service(FakeJdbc jdbc, boolean failClosed) {
        OrgScopeService svc = new OrgScopeService(jdbc);
        ReflectionTestUtils.setField(svc, "failClosed", failClosed);
        return svc;
    }

    @Test
    void nullIdsReturnEmpty() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> List.of();
        assertTrue(service(jdbc, true).visibleDeviceIds(null, 1L).isEmpty());
        assertTrue(service(jdbc, true).visibleDeviceIds(1L, null).isEmpty());
    }

    @Test
    void userWithoutOrgSeesWholeTenant() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> List.of();
        assertNull(service(jdbc, true).visibleDeviceIds(1L, 7L),
                "未绑定组织的用户按租户全量可见，这是既有产品语义");
    }

    @Test
    void inClauseIsParameterized() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> sql.contains("sys_user_org") ? List.of(10L, 20L, 30L) : List.of(100L);
        List<Long> ids = service(jdbc, true).visibleDeviceIds(1L, 7L);
        assertEquals(List.of(100L), ids);
        assertTrue(jdbc.lastSql.contains("IN (?,?,?)"), "必须使用占位符而不是拼接 ID: " + jdbc.lastSql);
        assertArrayEquals(new Object[]{10L, 20L, 30L}, jdbc.lastArgs);
    }

    @Test
    void queryFailureFailsClosed() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> {
            throw new RuntimeException("db down");
        };
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(jdbc, true).visibleDeviceIds(1L, 7L));
        assertEquals(503, ex.getCode());
    }

    @Test
    void failOpenOnlyWhenExplicitlyDisabled() {
        FakeJdbc jdbc = new FakeJdbc();
        jdbc.handler = sql -> {
            throw new RuntimeException("db down");
        };
        assertNull(service(jdbc, false).visibleDeviceIds(1L, 7L),
                "关闭 fail-closed 是紧急回滚开关，会临时取消组织隔离");
    }
}
