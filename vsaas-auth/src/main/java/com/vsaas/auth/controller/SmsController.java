package com.vsaas.auth.controller;

import com.vsaas.auth.dto.SmsSendRequest;
import com.vsaas.auth.service.SmsCodeService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 验证码发送（公开接口）。
 *
 * 防枚举：无论手机号是否绑定账号，一律返回成功且响应体相同。
 * 只有手机号确实绑定账号（reset 用途）或可用于注册（register 用途）时才真正下发。
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/sms")
@RequiredArgsConstructor
public class SmsController {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");

    private final SmsCodeService smsCodeService;
    private final JdbcTemplate jdbc;

    @PostMapping("/send")
    public Result<Map<String, Object>> send(@RequestBody SmsSendRequest req, HttpServletRequest http) {
        if (req.getPhone() == null || !PHONE.matcher(req.getPhone().trim()).matches()) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        String phone = req.getPhone().trim();
        String purpose = req.getPurpose();
        SmsCodeService.checkPurpose(purpose);

        // 是否真正下发取决于用途与账号状态，但响应必须一致，避免枚举。
        if (shouldIssue(phone, purpose)) {
            try {
                smsCodeService.issue(phone, purpose, clientIp(http));
            } catch (BusinessException e) {
                // 限流/冷却也统一成成功响应，否则可通过 429 探测手机号是否已注册
                log.warn("验证码下发被拒 phone={} purpose={} reason={}", mask(phone), purpose, e.getMessage());
            }
        } else {
            log.info("验证码无需下发 phone={} purpose={}", mask(phone), purpose);
        }
        return Result.success(Map.of("expiresIn", 300));
    }

    /**
     * register：手机号未被任何账号占用时才下发（已占用则静默跳过，避免暴露）。
     * reset：手机号绑定了至少一个启用状态的账号时才下发。
     */
    private boolean shouldIssue(String phone, String purpose) {
        if (SmsCodeService.PURPOSE_REGISTER.equals(purpose)) {
            Integer used = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE phone = ?", Integer.class, phone);
            return used == null || used == 0;
        }
        Integer bound = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE phone = ? AND status = 1", Integer.class, phone);
        return bound != null && bound > 0;
    }

    private String clientIp(HttpServletRequest req) {
        return req.getRemoteAddr();
    }

    static String mask(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
