package com.vsaas.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 降级实现：把验证码写进服务端日志。
 *
 * 风险：拿到日志即可重置任意账号密码。日志必须仅运维可见。
 * prod profile 下由 SmsModeGuard 拒绝启动，不允许带入生产。
 */
@Slf4j
@Component
public class LogSmsSender implements SmsSender {

    @Override
    public void send(String phone, String code, String purpose) {
        log.warn("[SMS-LOG-MODE] purpose={} phone={} code={} —— 降级模式，验证码仅写日志，严禁生产环境使用",
                purpose, maskPhone(phone), code);
    }

    @Override
    public String mode() {
        return "log";
    }

    /** 手机号脱敏：138****0001 */
    static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
