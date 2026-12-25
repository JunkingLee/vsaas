package com.vsaas.auth.controller;

import com.vsaas.auth.service.BlacklistService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.AuthPrincipal;
import com.vsaas.common.tenant.TenantContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth/blacklist")
@RequiredArgsConstructor
public class BlacklistController {

    private final BlacklistService blacklistService;

    @GetMapping
    public Result<?> list(@RequestParam(defaultValue = "50") int limit) {
        requireLogin();
        return Result.success(blacklistService.listActive(limit));
    }

    @PostMapping
    public Result<Map<String, Object>> block(@RequestBody BlockRequest req) {
        AuthPrincipal p = requireLogin();
        LocalDateTime expireAt = null;
        if (req.getExpireAt() != null && !req.getExpireAt().isBlank()) {
            try {
                expireAt = LocalDateTime.parse(req.getExpireAt().replace(' ', 'T').substring(0, Math.min(19, req.getExpireAt().length())));
            } catch (DateTimeParseException e) {
                throw new BusinessException(400, "expireAt 格式应为 yyyy-MM-ddTHH:mm:ss");
            }
        }
        long id = blacklistService.block(req.getSubjectType(), req.getSubjectValue(), req.getReason(),
                expireAt, p.userId(), p.tenantId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        return Result.success(data);
    }

    @DeleteMapping
    public Result<Void> unblock(@RequestParam String subjectType, @RequestParam String subjectValue) {
        requireLogin();
        blacklistService.unblock(subjectType, subjectValue);
        return Result.success();
    }

    private AuthPrincipal requireLogin() {
        AuthPrincipal p = TenantContext.principal();
        if (p == null) throw new BusinessException(401, "未登录");
        return p;
    }

    @Data
    public static class BlockRequest {
        private String subjectType;
        private String subjectValue;
        private String reason;
        private String expireAt;
    }
}
