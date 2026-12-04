package com.vsaas.tenant.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.PasswordPolicy;
import com.vsaas.common.security.RequireRole;
import com.vsaas.common.tenant.TenantContext;
import com.vsaas.tenant.entity.SysTenant;
import com.vsaas.tenant.mapper.SysTenantMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/** 租户管理属于平台运营能力，类级别仅放行 PLATFORM_ADMIN；个别只读接口单独放开。 */
@Slf4j
@RestController
@RequireRole("PLATFORM_ADMIN")
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final SysTenantMapper tenantMapper;
    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    /** 当前登录用户所在租户的基本信息（供控制台展示套餐/到期时间） */
    @RequireRole({"TENANT_ADMIN", "OPERATOR", "VIEWER"})
    @GetMapping("/current")
    public Result<SysTenant> current() {
        return Result.success(tenantMapper.selectById(TenantContext.getTenantId()));
    }

    @GetMapping("/list")
    public Result<Page<SysTenant>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<SysTenant> p = new Page<>(page, size);
        return Result.success(tenantMapper.selectPage(p,
                new LambdaQueryWrapper<SysTenant>().orderByDesc(SysTenant::getId)));
    }

    @GetMapping("/{id}")
    public Result<SysTenant> detail(@PathVariable Long id) {
        SysTenant t = tenantMapper.selectById(id);
        if (t == null) {
            throw new BusinessException(404, "租户不存在");
        }
        return Result.success(t);
    }

    /** 一次性开通租户：租户记录 + 套餐绑定 + 内置角色 + 首个租户管理员 */
    @PostMapping("/onboard")
    @Transactional
    public Result<SysTenant> onboard(@RequestBody OnboardRequest req) {
        if (req.getTenantCode() == null || !req.getTenantCode().matches("[a-z0-9][a-z0-9\\-]{2,31}")) {
            throw new BusinessException(400, "租户编码需为 3-32 位小写字母、数字或连字符");
        }
        if (req.getTenantName() == null || req.getTenantName().isBlank()) {
            throw new BusinessException(400, "租户名称不能为空");
        }
        if (req.getAdminUsername() == null || req.getAdminUsername().isBlank()) {
            throw new BusinessException(400, "管理员用户名不能为空");
        }
        PasswordPolicy.check(req.getAdminPassword());
        if (tenantMapper.selectCount(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantCode, req.getTenantCode())) > 0) {
            throw new BusinessException(400, "租户编码已存在");
        }
        SysTenant t = new SysTenant();
        t.setTenantCode(req.getTenantCode());
        t.setTenantName(req.getTenantName().trim());
        t.setStatus(1);
        t.setPackageId(req.getPackageId());
        t.setExpireTime(req.getExpireTime());
        t.setCreatedAt(LocalDateTime.now());
        t.setUpdatedAt(LocalDateTime.now());
        tenantMapper.insert(t);

        syncTenantPackage(t.getId(), req.getPackageId());

        String[][] roles = {{"TENANT_ADMIN", "租户管理员"}, {"OPERATOR", "操作员"}, {"VIEWER", "只读用户"}};
        for (String[] r : roles) {
            jdbc.update("INSERT INTO sys_role (tenant_id, role_code, role_name, status) VALUES (?, ?, ?, 1)",
                    t.getId(), r[0], r[1]);
        }
        jdbc.update("INSERT INTO sys_user (tenant_id, username, password, real_name, status, token_version) "
                        + "VALUES (?, ?, ?, ?, 1, 0)",
                t.getId(), req.getAdminUsername().trim(), encoder.encode(req.getAdminPassword()), "租户管理员");
        Long uid = jdbc.queryForObject("SELECT id FROM sys_user WHERE tenant_id = ? AND username = ?",
                Long.class, t.getId(), req.getAdminUsername().trim());
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) SELECT ?, id FROM sys_role "
                + "WHERE tenant_id = ? AND role_code = 'TENANT_ADMIN'", uid, t.getId());
        return Result.success(t);
    }

    @PutMapping("/{id}")
    @Transactional
    public Result<Void> update(@PathVariable Long id, @RequestBody SysTenant tenant) {
        SysTenant exist = tenantMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "租户不存在");
        }
        // 编码是登录标识，创建后不允许改动
        SysTenant upd = new SysTenant();
        upd.setId(id);
        upd.setTenantName(tenant.getTenantName());
        upd.setPackageId(tenant.getPackageId());
        upd.setExpireTime(tenant.getExpireTime());
        upd.setUpdatedAt(LocalDateTime.now());
        tenantMapper.updateById(upd);

        // sys_tenant.package_id 只是展示字段；配额与计费读取的是 billing_tenant_package，
        // 两边必须同步，否则改了套餐对配额/账单不生效。
        if (tenant.getPackageId() != null && !tenant.getPackageId().equals(exist.getPackageId())) {
            syncTenantPackage(id, tenant.getPackageId());
        }
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "status 只能为 0 或 1");
        }
        if (id.equals(TenantContext.getTenantId()) && status == 0) {
            throw new BusinessException(400, "不能停用自己所在的租户");
        }
        SysTenant t = new SysTenant();
        t.setId(id);
        t.setStatus(status);
        t.setUpdatedAt(LocalDateTime.now());
        tenantMapper.updateById(t);
        return Result.success();
    }

    /** 结束旧套餐绑定并写入新的一条有效记录；packageId 为空表示不改动 */
    private void syncTenantPackage(Long tenantId, Long packageId) {
        if (packageId == null) {
            return;
        }
        Integer exists = jdbc.queryForObject(
                "SELECT COUNT(*) FROM billing_package WHERE id = ?", Integer.class, packageId);
        if (exists == null || exists == 0) {
            throw new BusinessException(400, "套餐不存在: " + packageId);
        }
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("UPDATE billing_tenant_package SET status = 0, end_time = ? "
                + "WHERE tenant_id = ? AND status = 1", now, tenantId);
        jdbc.update("INSERT INTO billing_tenant_package (tenant_id, package_id, start_time, status) "
                + "VALUES (?, ?, ?, 1)", tenantId, packageId, now);
        log.info("租户套餐已变更 tenantId={} packageId={}", tenantId, packageId);
    }

    @Data
    public static class OnboardRequest {
        private String tenantCode;
        private String tenantName;
        private String adminUsername;
        private String adminPassword;
        /** 绑定的计费套餐；不填则该租户无有效套餐，配额走 vsaas.device.default-max-channels 兜底 */
        private Long packageId;
        private LocalDateTime expireTime;
    }
}
