package com.vsaas.alarm.listener;

import com.vsaas.alarm.ws.AlarmWsHub;
import com.vsaas.common.mq.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 跨进程消费告警事件。仅在 vsaas.mq.rabbit-enabled=true 时注册；
 * 此时生产者使用 RabbitEventPublisher，进程内 AlarmEventListener 不会再收到事件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vsaas.mq.rabbit-enabled", havingValue = "true")
public class AlarmRabbitListener {

    private final AlarmWsHub alarmWsHub;

    @RabbitListener(queues = AlarmRabbitConfig.QUEUE)
    public void onAlarmEvent(DomainEvent event) {
        if (event == null || !"alarm.created".equals(event.getType())) {
            return;
        }
        log.info("消费 Rabbit 告警事件 tenant={} bizId={}", event.getTenantId(), event.getBizId());
        alarmWsHub.pushToTenant(event.getTenantId(), event);
    }
}
