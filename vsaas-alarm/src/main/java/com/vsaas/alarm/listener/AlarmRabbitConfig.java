package com.vsaas.alarm.listener;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 开启 vsaas.mq.rabbit-enabled=true 后，告警服务从 RabbitMQ 消费 alarm.* 事件。
 * 默认关闭：未接 Rabbit 时事件走进程内 LocalEventPublisher，见 AlarmEventListener。
 */
@Configuration
@EnableRabbit
@ConditionalOnProperty(name = "vsaas.mq.rabbit-enabled", havingValue = "true")
public class AlarmRabbitConfig {

    public static final String QUEUE = "vsaas.alarm";

    @Bean
    public Queue alarmQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Binding alarmBinding(Queue alarmQueue, TopicExchange vsaasEventsExchange) {
        return BindingBuilder.bind(alarmQueue).to(vsaasEventsExchange).with("alarm.#");
    }
}
