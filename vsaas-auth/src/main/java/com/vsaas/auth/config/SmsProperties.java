package com.vsaas.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "vsaas.sms")
public class SmsProperties {
    /**
     * 下发方式：log（降级，写日志）| 后续可扩展 aliyun / tencent。
     * prod profile 下配成 log 会被 SmsModeGuard 拒绝启动。
     */
    private String mode = "log";
    /** 验证码有效期（秒） */
    private int ttlSeconds = 300;
    /** 同一手机号同一用途的发送冷却（秒） */
    private int cooldownSeconds = 60;
    /** 单个验证码的最大校验失败次数，超过即作废 */
    private int maxAttempts = 5;
}
