package com.vsaas.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.auth.dto.RegisterRequest;
import com.vsaas.auth.entity.SysUser;
import com.vsaas.auth.mapper.SysUserMapper;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.security.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 租户自助注册（公开接口）。
 *
 * 与 TenantController.onboard 的差异：不要求 PLATFORM_ADMIN，
 * 租户编码由系统生成（避免与用户输入冲突、避免暴露已占用编码），
 * 固定绑定 basic 套餐并给 7 天试用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterService {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
    private static final int TRIAL_DAYS = 7;
    private static final String TRIAL_PACKAGE_CODE = "basic";

    private final SmsCodeService smsCodeService;
    private final SysUserMapper sysUserMapper;
    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Transactional
    public Map<String, Object> register(RegisterRequest req) {
        String phone = req.getAdminPhone() == null ? "" : req.getAdminPhone().trim();
        if (!PHONE.matcher(phone).matches()) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        if (req.getTenantName() == null || req.getTenantName().isBlank()) {
            throw new BusinessException(400, "企业名称不能为空");
        }
        if (req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        PasswordPolicy.check(req.getAdminPassword());

        // 验证码单次有效；校验失败即消费掉，不可重试
        if (!smsCodeService.verify(phone, SmsCodeService.PURPOSE_REGISTER, req.getCode().trim())) {
            throw new BusinessException(400, "验证码错误或已过期");
        }

        // 手机号已被占用：验证码已消费，这里给出明确提示（注册场景必须告知用户）
        Integer used = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE phone = ?", Integer.class, phone);
        if (used != null && used > 0) {
            throw new BusinessException(400, "该手机号已注册，请直接登录");
        }

        String tenantCode = generateTenantCode();
        Long packageId = jdbc.query(
                "SELECT id FROM billing_package WHERE package_code = ?",
                rs -> rs.next() ? rs.getLong(1) : null, TRIAL_PACKAGE_CODE);

        LocalDateTime now = LocalDateTime.now();
        Long tenantId = jdbc.queryForObject(
                "INSERT INTO sys_tenant (tenant_code, tenant_name, status, package_id, expire_time, created_at, updated_at) "
                        + "VALUES (?, ?, 1, ?, ?, ?, ?) RETURNING id",
                Long.class, tenantCode, req.getTenantName().trim(), packageId,
                now.plusDays(TRIAL_DAYS), now, now);

        if (packageId != null) {
            jdbc.update("INSERT INTO billing_tenant_package (tenant_id, package_id, start_time, status) "
                    + "VALUES (?, ?, ?, 1)", tenantId, packageId, now);
        }

        String[][] roles = {{"TENANT_ADMIN", "租户管理员"}, {"OPERATOR", "操作员"}, {"VIEWER", "只读用户"}};
        for (String[] r : roles) {
            jdbc.update("INSERT INTO sys_role (tenant_id, role_code, role_name, status) VALUES (?, ?, ?, 1)",
                    tenantId, r[0], r[1]);
        }

        jdbc.update("INSERT INTO sys_user (tenant_id, username, password, real_name, phone, status, token_version) "
                        + "VALUES (?, ?, ?, ?, ?, 1, 0)",
                tenantId, phone, encoder.encode(req.getAdminPassword()), "租户管理员", phone);
        Long userId = jdbc.queryForObject("SELECT id FROM sys_user WHERE tenant_id = ? AND username = ?",
                Long.class, tenantId, phone);
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) SELECT ?, id FROM sys_role "
                + "WHERE tenant_id = ? AND role_code = 'TENANT_ADMIN'", userId, tenantId);

        log.info("租户自助注册完成 tenantId={} tenantCode={} userId={}", tenantId, tenantCode, userId);
        return Map.of("tenantCode", tenantCode);
    }

    /** TEN- + 4 位序号，取当前最大 id + 1，冲突时递增重试。 */
    private String generateTenantCode() {
        Long maxId = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM sys_tenant", Long.class);
        long next = (maxId == null ? 0 : maxId) + 1;
        for (int i = 0; i < 20; i++) {
            String code = String.format("TEN-%04d", next + i);
            Integer exists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_tenant WHERE tenant_code = ?", Integer.class, code);
            if (exists != null && exists == 0) return code;
        }
        throw new BusinessException(500, "租户编码生成失败，请重试");
    }

    /** 供 controller 预检用：手机号是否已被占用 */
    boolean phoneTaken(String phone) {
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, phone).last("LIMIT 1"));
        return !list.isEmpty();
    }
}
