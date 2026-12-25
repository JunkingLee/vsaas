package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@Order(50)
@RequiredArgsConstructor
public class AppPushChannel implements NotifyChannel {

    private final JdbcTemplate jdbc;

    @Value("${vsaas.notify.app-push-enabled:false}")
    private boolean enabled;

    @Override
    public String channel() {
        return "APP";
    }

    @Override
    public boolean send(DispatchRequest request) {
        if (!enabled || request.userId() == null) return false;
        List<Map<String, Object>> tokens = jdbc.queryForList(
                "SELECT platform, push_token FROM notify_device_token WHERE user_id = ? AND status = 1",
                request.userId());
        if (tokens.isEmpty()) return false;
        for (Map<String, Object> t : tokens) {
            log.info("[NOTIFY-APP] platform={} token={}... title={}",
                    t.get("platform"),
                    String.valueOf(t.get("push_token")).substring(0, Math.min(8, String.valueOf(t.get("push_token")).length())),
                    request.title());
        }
        return true;
    }
}
