package com.vsaas.notify.listener;

import com.vsaas.common.mq.DomainEvent;
import com.vsaas.notify.service.NotifyDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vsaas.mq.rabbit-enabled", havingValue = "true")
public class NotifyRabbitListener {

    private final NotifyDispatchService dispatch;

    @RabbitListener(queues = NotifyRabbitConfig.QUEUE)
    public void onEvent(DomainEvent event) {
        if (event == null || event.getTenantId() == null) return;
        String type = event.getType() != null ? event.getType() : "";
        try {
            if (type.startsWith("alarm.")) {
                Map<String, String> vars = toStringMap(event.getPayload());
                vars.putIfAbsent("alarmType", vars.getOrDefault("alarmType", type));
                vars.putIfAbsent("channelId", vars.getOrDefault("channelId", event.getBizId() != null ? event.getBizId() : ""));
                dispatch.send(event.getTenantId(), null, "ALARM_CREATED",
                        null, null, "WARN", "alarm", event.getBizId(), "IN_APP,WS", vars);
            } else if (type.startsWith("notify.")) {
                Map<String, String> vars = toStringMap(event.getPayload());
                String template = vars.getOrDefault("templateCode", type);
                String channels = vars.getOrDefault("channels", "IN_APP,WS");
                Long userId = vars.containsKey("userId") ? Long.valueOf(vars.get("userId")) : null;
                dispatch.send(event.getTenantId(), userId, template,
                        vars.get("title"), vars.get("body"),
                        vars.getOrDefault("level", "INFO"),
                        vars.get("bizType"), event.getBizId(), channels, vars);
            }
        } catch (Exception e) {
            log.error("notify consume fail type={} err={}", type, e.getMessage());
        }
    }

    private static Map<String, String> toStringMap(Map<String, Object> payload) {
        Map<String, String> m = new HashMap<>();
        if (payload == null) return m;
        payload.forEach((k, v) -> m.put(k, v != null ? String.valueOf(v) : ""));
        return m;
    }
}
