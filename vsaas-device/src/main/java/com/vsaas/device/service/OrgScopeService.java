package com.vsaas.device.service;

import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrgScopeService {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 组织范围查询失败时是否 fail-closed（默认 true）。
     * 仅在紧急回滚时设为 false：那样会把可见范围放宽到整个租户，等于临时取消组织隔离。
     */
    @Value("${vsaas.device.org-scope-fail-closed:true}")
    private boolean failClosed;

    /**
     * 返回该用户可见的设备 ID。
     * 返回 null 表示"用户未绑定任何组织"，调用方按租户全量可见处理（组织隔离为可选能力）。
     * 查询异常时绝不返回 null：否则一次数据库抖动就会把用户的可见范围放宽到整个租户。
     */
    public List<Long> visibleDeviceIds(Long tenantId, Long userId) {
        if (tenantId == null || userId == null) {
            return Collections.emptyList();
        }
        try {
            List<Long> orgIds = jdbcTemplate.queryForList(
                    "SELECT org_id FROM sys_user_org WHERE user_id = ?", Long.class, userId);
            if (orgIds == null || orgIds.isEmpty()) {
                return null;
            }
            // 参数化 IN：组织 ID 来自数据库，但仍统一走占位符，避免任何拼接
            String placeholders = String.join(",", Collections.nCopies(orgIds.size(), "?"));
            return jdbcTemplate.queryForList(
                    "SELECT DISTINCT device_id FROM device_org WHERE org_id IN (" + placeholders + ")",
                    Long.class, orgIds.toArray());
        } catch (Exception e) {
            log.error("查询组织可见范围失败 tenantId={} userId={}", tenantId, userId, e);
            if (failClosed) {
                throw new BusinessException(503, "组织范围查询失败，请稍后重试");
            }
            log.warn("org-scope-fail-closed=false：组织隔离已临时失效，tenantId={} userId={}", tenantId, userId);
            return null;
        }
    }
}
