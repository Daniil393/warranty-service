package com.warranty.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class RabbitConfig {
    @Bean
    TopicExchange warrantyExchange(@Value("${app.rabbit.exchange}") String name) { return new TopicExchange(name); }
    @Bean
    Queue notificationQueue(@Value("${app.rabbit.queue}") String name) { return new Queue(name, true); }
    @Bean
    Binding notificationBinding(Queue notificationQueue, TopicExchange warrantyExchange,
                                @Value("${app.rabbit.status-routing-key}") String routingKey) {
        return BindingBuilder.bind(notificationQueue).to(warrantyExchange).with(routingKey);
    }
    @Bean
    MessageConverter messageConverter() { return new JacksonJsonMessageConverter(); }
}
