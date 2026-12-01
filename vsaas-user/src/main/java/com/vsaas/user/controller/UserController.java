package com.vsaas.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.RequireRole;
import com.vsaas.common.security.PasswordPolicy;
import com.vsaas.user.entity.SysRole;
import com.vsaas.user.mapper.SysRoleMapper;
import com.vsaas.common.tenant.TenantContext;
import com.vsaas.user.entity.SysUser;
import com.vsaas.user.entity.SysUserRole;
import com.vsaas.user.mapper.SysUserMapper;
import com.vsaas.user.mapper.SysUserRoleMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequireRole("TENANT_ADMIN")
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @GetMapping("/list")
    public Result<Page<SysUser>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String username) {
        Long tenantId = requireTenant();
        Page<SysUser> p = new Page<>(page, size);
        LambdaQueryWrapper<SysUser> q = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .like(username != null, SysUser::getUsername, username)
                .orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(p, q);
        result.getRecords().forEach(u -> u.setPassword(null));
        return Result.success(result);
    }

    @PostMapping
    public Result<SysUser> create(@RequestBody CreateUserRequest req) {
        Long tenantId = requireTenant();
        if (req.getUsername() == null || req.getUsername().isBlank()) {
            throw new BusinessException(400, "用户名不能为空");
        }
        PasswordPolicy.check(req.getPassword());
        validateRoles(tenantId, req.getRoleIds());
        long cnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getUsername, req.getUsername()));
        if (cnt > 0) {
            throw new BusinessException(400, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setTenantId(tenantId);
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        if (req.getRoleIds() != null) {
            for (Long roleId : req.getRoleIds()) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(user.getId());
                ur.setRoleId(roleId);
                userRoleMapper.insert(ur);
            }
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody SysUser user) {
        Long tenantId = requireTenant();
        SysUser exist = userMapper.selectById(id);
        if (exist == null || !exist.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setId(id);
        user.setTenantId(tenantId);
        user.setPassword(null);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        Long tenantId = requireTenant();
        SysUser exist = userMapper.selectById(id);
        if (exist == null || !exist.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "用户不存在");
        }
        SysUser u = new SysUser();
        u.setId(id);
        u.setStatus(status);
        u.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(u);
        return Result.success();
    }

    @GetMapping("/{id}/roles")
    public Result<List<Long>> getUserRoles(@PathVariable Long id) {
        SysUser target = userMapper.selectById(id);
        if (target == null || !target.getTenantId().equals(requireTenant())) {
            throw new BusinessException(404, "用户不存在");
        }
        List<SysUserRole> list = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        return Result.success(list.stream().map(SysUserRole::getRoleId).collect(Collectors.toList()));
    }

    @PutMapping("/{id}/roles")
    public Result<Void> setUserRoles(@PathVariable Long id, @RequestBody List<Long> roleIds) {
        Long tenantId = requireTenant();
        SysUser exist = userMapper.selectById(id);
        if (exist == null || !exist.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "用户不存在");
        }
        validateRoles(tenantId, roleIds);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        if (roleIds != null) {
            for (Long roleId : roleIds) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(id);
                ur.setRoleId(roleId);
                userRoleMapper.insert(ur);
            }
        }
        return Result.success();
    }

    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody ResetPasswordRequest req) {
        Long tenantId = requireTenant();
        SysUser exist = userMapper.selectById(id);
        if (exist == null || !exist.getTenantId().equals(tenantId)) {
            throw new BusinessException(404, "用户不存在");
        }
        PasswordPolicy.check(req.getNewPassword());
        SysUser u = new SysUser();
        u.setId(id);
        u.setPassword(passwordEncoder.encode(req.getNewPassword()));
        u.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(u);
        // 同步使该用户已签发的 refresh token 失效
        userMapper.bumpTokenVersion(id);
        return Result.success();
    }

    /** 角色必须属于当前租户；PLATFORM_ADMIN 只能由平台管理员授予 */
    private void validateRoles(Long tenantId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) return;
        List<Long> distinct = roleIds.stream().distinct().collect(Collectors.toList());
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId).in(SysRole::getId, distinct));
        if (roles.size() != distinct.size()) {
            throw new BusinessException(400, "包含不存在的角色");
        }
        boolean privileged = roles.stream().anyMatch(r -> "PLATFORM_ADMIN".equals(r.getRoleCode()));
        if (privileged && !TenantContext.isPlatformAdmin()) {
            throw new BusinessException(403, "无权授予平台管理员角色");
        }
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) throw new BusinessException(401, "租户信息缺失");
        return tenantId;
    }

    @Data
    public static class ResetPasswordRequest {
        private String newPassword;
    }

    @Data
    public static class CreateUserRequest {
        private String username;
        private String password;
        private String realName;
        private String phone;
        private String email;
        private List<Long> roleIds;
    }
}
