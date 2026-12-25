package com.vsaas.auth.service;

import com.vsaas.common.core.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BlacklistService {

    public static final String TYPE_USER = "USER";
    public static final String TYPE_IP = "IP";
    public static final String TYPE_PHONE = "PHONE";

    private final JdbcTemplate jdbc;

    public void assertNotBlocked(String username, String phone, String ip) {
        if (username != null && !username.isBlank() && isBlocked(TYPE_USER, username.trim().toLowerCase())) {
            throw new BusinessException(403, "账号已被限制登录");
        }
        if (phone != null && !phone.isBlank() && isBlocked(TYPE_PHONE, phone.trim())) {
            throw new BusinessException(403, "手机号已被限制登录");
        }
        if (ip != null && !ip.isBlank() && isBlocked(TYPE_IP, ip.trim())) {
            throw new BusinessException(403, "当前网络环境已被限制登录");
        }
    }

    public boolean isBlocked(String subjectType, String subjectValue) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT expire_at FROM auth_blacklist WHERE subject_type = ? AND subject_value = ? AND status = 1 LIMIT 1",
                subjectType, subjectValue);
        if (rows.isEmpty()) return false;
        Object exp = rows.get(0).get("expire_at");
        if (exp == null) return true;
        LocalDateTime expireAt = exp instanceof LocalDateTime
                ? (LocalDateTime) exp
                : LocalDateTime.parse(exp.toString().replace(' ', 'T').substring(0, 19));
        return expireAt.isAfter(LocalDateTime.now());
    }

    public long block(String subjectType, String subjectValue, String reason,
                      LocalDateTime expireAt, Long operatorId, Long tenantId) {
        if (subjectType == null || subjectValue == null || subjectValue.isBlank()) {
            throw new BusinessException(400, "拉黑对象不能为空");
        }
        String type = subjectType.trim().toUpperCase();
        if (!TYPE_USER.equals(type) && !TYPE_IP.equals(type) && !TYPE_PHONE.equals(type)) {
            throw new BusinessException(400, "subjectType 仅支持 USER / IP / PHONE");
        }
        String value = TYPE_USER.equals(type) ? subjectValue.trim().toLowerCase() : subjectValue.trim();
        jdbc.update("UPDATE auth_blacklist SET status = 0, updated_at = ? WHERE subject_type = ? AND subject_value = ? AND status = 1",
                LocalDateTime.now(), type, value);
        jdbc.update(
                "INSERT INTO auth_blacklist(tenant_id, subject_type, subject_value, reason, status, expire_at, created_by, created_at, updated_at) VALUES (?,?,?,?,1,?,?,?,?)",
                tenantId, type, value, reason, expireAt, operatorId, LocalDateTime.now(), LocalDateTime.now());
        Long id = jdbc.queryForObject("SELECT id FROM auth_blacklist WHERE subject_type = ? AND subject_value = ? AND status = 1 ORDER BY id DESC LIMIT 1",
                Long.class, type, value);
        return id == null ? 0L : id;
    }

    public void unblock(String subjectType, String subjectValue) {
        String type = subjectType.trim().toUpperCase();
        String value = TYPE_USER.equals(type) ? subjectValue.trim().toLowerCase() : subjectValue.trim();
        jdbc.update("UPDATE auth_blacklist SET status = 0, updated_at = ? WHERE subject_type = ? AND subject_value = ? AND status = 1",
                LocalDateTime.now(), type, value);
    }

    public List<Map<String, Object>> listActive(int limit) {
        int n = Math.min(Math.max(limit, 1), 200);
        return jdbc.queryForList(
                "SELECT id, tenant_id, subject_type, subject_value, reason, expire_at, created_at FROM auth_blacklist WHERE status = 1 ORDER BY id DESC LIMIT ?", n);
    }
}
