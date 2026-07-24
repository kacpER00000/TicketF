package org.ticketf_backend.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "ticket-exchange";
    public static final String PAYMENT_QUEUE = "payment-success-queue";
    public static final String ROUTING_KEY = "payment.success";

    @Bean
    public Queue paymentQueue(){
        return new Queue(PAYMENT_QUEUE,true);
    }

    @Bean
    public TopicExchange ticketExchange(){
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Binding paymentBinding(Queue paymentQueue, TopicExchange ticketExchange){
        return BindingBuilder.bind(paymentQueue).to(ticketExchange).with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
