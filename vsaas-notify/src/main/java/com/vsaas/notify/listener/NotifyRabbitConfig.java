package com.vsaas.notify.listener;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
@ConditionalOnProperty(name = "vsaas.mq.rabbit-enabled", havingValue = "true")
public class NotifyRabbitConfig {
    public static final String QUEUE = "vsaas.notify";
    @Bean public Queue notifyQueue() { return QueueBuilder.durable(QUEUE).build(); }
    @Bean public Binding notifyBindingNotify(Queue notifyQueue, TopicExchange vsaasEventsExchange) {
        return BindingBuilder.bind(notifyQueue).to(vsaasEventsExchange).with("notify.#");
    }
    @Bean public Binding notifyBindingAlarm(Queue notifyQueue, TopicExchange vsaasEventsExchange) {
        return BindingBuilder.bind(notifyQueue).to(vsaasEventsExchange).with("alarm.#");
    }
}
