package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(30)
public class SmsPushChannel implements NotifyChannel {

    private final JdbcTemplate jdbc;

    @Value("${vsaas.notify.sms-mode:log}")
    private String smsMode;

    public SmsPushChannel(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String channel() {
        return "SMS";
    }

    @Override
    public boolean send(DispatchRequest request) {
        String phone = request.target();
        if (phone == null || phone.isBlank()) {
            if (request.userId() != null) {
                try {
                    phone = jdbc.queryForObject("SELECT phone FROM sys_user WHERE id = ?", String.class, request.userId());
                } catch (Exception ignored) {
                    phone = null;
                }
            }
        }
        if (phone == null || phone.isBlank()) return false;
        String text = request.body();
        if ("log".equalsIgnoreCase(smsMode)) {
            log.info("[NOTIFY-SMS] phone={} text={}", mask(phone), text);
            return true;
        }
        log.warn("[NOTIFY-SMS] sms-mode={} 未实现真实网关，降级写日志 phone={}", smsMode, mask(phone));
        log.info("[NOTIFY-SMS] phone={} text={}", mask(phone), text);
        return true;
    }

    private static String mask(String phone) {
        if (phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
