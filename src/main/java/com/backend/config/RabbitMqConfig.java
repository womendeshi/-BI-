package com.backend.config;

import com.backend.mq.BiMqConstant;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置类
 * 自动创建交换机、队列和绑定关系
 */
@Configuration
public class RabbitMqConfig {

    /**
     * 创建 BI 队列
     */
    @Bean
    public Queue biQueue() {
        // durable: true 表示队列持久化
        return new Queue(BiMqConstant.BI_QUEUE_NAME, true);
    }

    /**
     * 创建 BI 交换机
     */
    @Bean
    public DirectExchange biExchange() {
        return new DirectExchange(BiMqConstant.BI_EXCHANGE_NAME);
    }

    /**
     * 绑定队列和交换机
     */
    @Bean
    public Binding biBinding(Queue biQueue, DirectExchange biExchange) {
        return BindingBuilder
                .bind(biQueue)
                .to(biExchange)
                .with(BiMqConstant.BI_ROUTING_KEY);
    }
}
