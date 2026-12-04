package com.vsaas.auth;

import com.vsaas.common.security.JwtUtils;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 真实 PostgreSQL 上的迁移基线与 refresh token 轮换回归测试。
 *
 * 仅在设置了 VSAAS_IT_DB（JDBC URL）时执行；未设置时整类跳过，
 * 这样本地 `mvn package` 与 Docker 构建不会因为没有数据库而失败。
 * CI 通过 services.postgres + VSAAS_IT_DB 环境变量开启。
 */
@EnabledIfEnvironmentVariable(named = "VSAAS_IT_DB", matches = ".+")
class MigrationBaselineTest {

    private static final String SCHEMA = "it_migration_baseline";

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? fallback : v;
    }

    private static Flyway flyway() {
        return Flyway.configure()
                .dataSource(System.getenv("VSAAS_IT_DB"),
                        env("VSAAS_IT_DB_USER", "vsaas"),
                        env("VSAAS_IT_DB_PASSWORD", ""))
                .schemas(SCHEMA)
                .createSchemas(true)
                .cleanDisabled(false)
                .locations("classpath:db/migration")
                .load();
    }

    private static Connection connect() throws Exception {
        Connection c = DriverManager.getConnection(System.getenv("VSAAS_IT_DB"),
                env("VSAAS_IT_DB_USER", "vsaas"),
                env("VSAAS_IT_DB_PASSWORD", ""));
        c.setSchema(SCHEMA);
        return c;
    }

    private static Set<String> columns(Connection c, String table) throws Exception {
        Set<String> cols = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT column_name FROM information_schema.columns WHERE table_schema = ? AND table_name = ?")) {
            ps.setString(1, SCHEMA);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cols.add(rs.getString(1));
                }
            }
        }
        return cols;
    }

    private static boolean indexExists(Connection c, String name) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM pg_indexes WHERE schemaname = ? AND indexname = ?")) {
            ps.setString(1, SCHEMA);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Test
    void migrationsApplyAndSchemaMatchesEntities() throws Exception {
        Flyway fw = flyway();
        fw.clean();
        MigrateResult result = fw.migrate();
        assertEquals(4, result.migrationsExecuted, "V1~V4 必须全部成功执行");

        try (Connection c = connect()) {
            List<String> tables = new ArrayList<>();
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT table_name FROM information_schema.tables "
                                 + "WHERE table_schema = '" + SCHEMA + "' AND table_name <> 'flyway_schema_history'")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            assertTrue(tables.size() >= 22, "业务表数量不足: " + tables.size());
            assertTrue(tables.contains("sys_tenant"));
            assertTrue(tables.contains("sys_menu"));
            assertTrue(tables.contains("billing_tenant_package"));

            // 实体映射修复：SysMenu.sortOrder -> sort 列，SysOrg.createdAt
            assertTrue(columns(c, "sys_menu").contains("sort"), "sys_menu 必须有 sort 列");
            assertTrue(columns(c, "sys_org").contains("created_at"), "sys_org 必须有 created_at 列");

            // 加固迁移
            assertTrue(columns(c, "sys_user").contains("token_version"));
            assertTrue(columns(c, "sys_user").contains("refresh_jti"), "V4 必须补上 refresh_jti");
            assertTrue(indexExists(c, "uq_bill_tenant_month"));
            assertTrue(indexExists(c, "uq_user_role"));
            assertTrue(indexExists(c, "idx_tenant_package_tenant"));

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sys_menu WHERE menu_name = '角色管理'")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "菜单种子里的错别字必须已被 V4 修正");
            }
        }
    }

    @Test
    void refreshTokenRotationInvalidatesOldToken() throws Exception {
        Flyway fw = flyway();
        fw.clean();
        fw.migrate();

        try (Connection c = connect()) {
            long tenantId;
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "INSERT INTO sys_tenant (tenant_code, tenant_name, status) "
                                 + "VALUES ('it-rot', '轮换测试', 1) RETURNING id")) {
                assertTrue(rs.next());
                tenantId = rs.getLong(1);
            }
            long userId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sys_user (tenant_id, username, password, status, token_version) "
                            + "VALUES (?, 'rot-user', 'x', 1, 0) RETURNING id")) {
                ps.setLong(1, tenantId);
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    userId = rs.getLong(1);
                }
            }

            String first = "jti-first";
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE sys_user SET refresh_jti = ? WHERE id = ?")) {
                ps.setString(1, first);
                ps.setLong(2, userId);
                assertEquals(1, ps.executeUpdate());
            }
            assertTrue(JwtUtils.refreshJtiMatches(first, readJti(c, userId)));

            String second = "jti-second";
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE sys_user SET refresh_jti = ? WHERE id = ?")) {
                ps.setString(1, second);
                ps.setLong(2, userId);
                assertEquals(1, ps.executeUpdate());
            }
            assertFalse(JwtUtils.refreshJtiMatches(first, readJti(c, userId)),
                    "轮换后旧 refresh token 必须失效");
            assertTrue(JwtUtils.refreshJtiMatches(second, readJti(c, userId)));

            // 登出：清空 jti，任何令牌都不再可用
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE sys_user SET refresh_jti = NULL, token_version = token_version + 1 WHERE id = ?")) {
                ps.setLong(1, userId);
                assertEquals(1, ps.executeUpdate());
            }
            assertFalse(JwtUtils.refreshJtiMatches(second, readJti(c, userId)));
        }
    }

    private static String readJti(Connection c, long userId) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SELECT refresh_jti FROM sys_user WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
