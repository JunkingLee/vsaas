package com.vsaas.auth.config;

import com.vsaas.auth.service.SmsSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * fail-closed：prod profile 下若短信处于降级模式，拒绝服务就绪。
 *
 * 用 ApplicationReadyEvent 而非 @PostConstruct：此时 SmsSender 已完成装配，
 * 能同时校验配置值与实际生效的实现类。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SmsModeGuard {

    private final SmsProperties props;
    private final SmsSender sender;
    private final Environment env;

    @EventListener(ApplicationReadyEvent.class)
    public void verify() {
        boolean prod = Arrays.asList(env.getActiveProfiles()).contains("prod");
        if (prod && "log".equals(props.getMode())) {
            throw new IllegalStateException(
                    "拒绝启动：prod profile 下 vsaas.sms.mode 不能为 log（降级模式会把验证码写进日志）。"
                            + "请配置真实短信网关，或确认当前不是生产环境。");
        }
        log.info("短信下发方式已启用: configured={} effective={}", props.getMode(), sender.mode());
    }
}
