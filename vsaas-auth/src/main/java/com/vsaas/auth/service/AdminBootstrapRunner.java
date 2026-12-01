package com.vsaas.auth.service;

import com.vsaas.common.security.PasswordPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 首次部署引导：库里没有任何用户且设置了 VSAAS_BOOTSTRAP_ADMIN_PASSWORD 时，
 * 创建平台租户、内置角色和平台管理员。生产环境不再导入带弱口令的 seed-demo.sql。
 */
@Slf4j
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final String password;
    private final String username;

    public AdminBootstrapRunner(JdbcTemplate jdbc,
                                @Value("${vsaas.bootstrap.admin-password:}") String password,
                                @Value("${vsaas.bootstrap.admin-username:admin}") String username) {
        this.jdbc = jdbc;
        this.password = password;
        this.username = username;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long users = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user", Long.class);
        if (users != null && users > 0) return;
        if (password == null || password.isBlank()) {
            log.warn("系统中没有任何用户，且未设置 VSAAS_BOOTSTRAP_ADMIN_PASSWORD，无法登录。请设置后重启。");
            return;
        }
        PasswordPolicy.check(password);
        jdbc.update("INSERT INTO sys_tenant (id, tenant_code, tenant_name, status) VALUES (1, 'platform', '平台运营', 1) "
                + "ON CONFLICT (id) DO NOTHING");
        jdbc.execute("SELECT setval(pg_get_serial_sequence('sys_tenant','id'), GREATEST((SELECT MAX(id) FROM sys_tenant), 1))");
        String[][] roles = {{"PLATFORM_ADMIN", "平台管理员"}, {"TENANT_ADMIN", "租户管理员"},
                {"OPERATOR", "操作员"}, {"VIEWER", "只读用户"}};
        for (String[] r : roles) {
            jdbc.update("INSERT INTO sys_role (tenant_id, role_code, role_name, status) VALUES (1, ?, ?, 1) "
                    + "ON CONFLICT (tenant_id, role_code) DO NOTHING", r[0], r[1]);
        }
        jdbc.update("INSERT INTO sys_user (tenant_id, username, password, real_name, status, token_version) "
                        + "VALUES (1, ?, ?, '平台管理员', 1, 0)",
                username, new BCryptPasswordEncoder(10).encode(password));
        Long uid = jdbc.queryForObject("SELECT id FROM sys_user WHERE tenant_id = 1 AND username = ?", Long.class, username);
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) SELECT ?, id FROM sys_role "
                + "WHERE tenant_id = 1 AND role_code IN ('PLATFORM_ADMIN','TENANT_ADMIN')", uid);
        log.info("已创建平台管理员 {}，请登录后立即修改密码并移除 VSAAS_BOOTSTRAP_ADMIN_PASSWORD", username);
    }
}
