package org.ticketf_backend.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultClassMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.listener.Topic;

@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "ticket-exchange";
    public static final String PAYMENT_QUEUE = "payment-success-queue";
    public static final String ROUTING_KEY = "payment.success";
    
    public static final String DLX_EXCHANGE_NAME = "ticket-dlx";
    public static final String DLQ_PAYMENT_QUEUE = "payment-success-dlq";
    public static final String DLQ_ROUTING_KEY = "payment.dlq";

    public static final String REFUND_EXCHANGE_NAME = "refund-exchange";
    public static final String REFUND_QUEUE = "refund-queue";
    public static final String REFUND_ROUTING_KEY = "refund";

    public static final String DLX_REFUND_EXCHANGE_NAME = "refund-dlx";
    public static final String DLQ_REFUND_QUEUE = "refund-dlq";
    public static final String DLQ_REFUND_ROUTING_KEY = "refund.dlq";

    public static final String EMAIL_EXCHANGE_NAME = "email-exchange";
    public static final String EMAIL_QUEUE = "email-queue";
    public static final String EMAIL_ROUTING_KEY = "email.key";

    public static final String DLX_EMAIL_EXCHANGE_NAME = "email-dlx";
    public static final String DLQ_EMAIL_QUEUE = "email-dlq";
    public static final String DLQ_EMAIL_ROUTING_KEY = "email.dlq";

    public static final String CART_STANDING_TTL_EXCHANGE_NAME = "cart-standing-ttl-exchange";
    public static final String CART_STANDING_TTL_QUEUE = "cart-standing-ttl-queue";
    public static final String CART_STANDING_TTL_ROUTING_KEY = "cart-standing-ttl.key";

    public static final String DLX_CART_STANDING_EXCHANGE_NAME = "cart-standing-exchange-dlx";
    public static final String DLQ_CART_STANDING_QUEUE = "cart-standing-queue-dlq";
    public static final String DLQ_CART_STANDING_ROUTING_KEY = "cart-standing.dlq";

    @Bean
    public Queue paymentQueue(){
        return QueueBuilder.durable(PAYMENT_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE_NAME)
                .withArgument("x-dead-letter-routing-key", DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue emailQueue(){
        return QueueBuilder.durable(EMAIL_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EMAIL_EXCHANGE_NAME)
                .withArgument("x-dead-letter-routing-key", DLQ_EMAIL_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue refundQueue(){
        return QueueBuilder.durable(REFUND_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_REFUND_EXCHANGE_NAME)
                .withArgument("x-dead-letter-routing-key", DLQ_REFUND_ROUTING_KEY)
                .build();
    }

    @Bean
    public TopicExchange refundTopicExchange(){ return new TopicExchange(REFUND_EXCHANGE_NAME); }
    @Bean
    public Binding refundBinding(){ return BindingBuilder.bind(refundQueue()).to(refundTopicExchange()).with(REFUND_ROUTING_KEY); }

    @Bean
    public TopicExchange cartStandingExchange(){
        return new TopicExchange(CART_STANDING_TTL_EXCHANGE_NAME);
    }

    @Bean
    public Queue cartStandingQueue(){
        return QueueBuilder.durable(CART_STANDING_TTL_QUEUE)
                .withArgument("x-message-ttl", 300000)
                .withArgument("x-dead-letter-exchange", DLX_CART_STANDING_EXCHANGE_NAME)
                .withArgument("x-dead-letter-routing-key", DLQ_CART_STANDING_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding cartStandingBinding(){
        return BindingBuilder.bind(cartStandingQueue()).to(cartStandingExchange()).with(CART_STANDING_TTL_ROUTING_KEY);
    }

    @Bean
    public TopicExchange deadCartStandingExchange(){
        return new TopicExchange(DLX_CART_STANDING_EXCHANGE_NAME);
    }

    @Bean
    public Queue deadCartStandingQueue(){
        return QueueBuilder.durable(DLQ_CART_STANDING_QUEUE).build();
    }

    @Bean
    public Binding deadCartStandingBinding(){
        return BindingBuilder.bind(deadCartStandingQueue()).to(deadCartStandingExchange()).with(DLQ_CART_STANDING_ROUTING_KEY);
    }

    @Bean
    public TopicExchange deadRefundExchange() { return new TopicExchange(DLX_REFUND_EXCHANGE_NAME); }

    @Bean
    public Queue deadRefundQueue(){ return QueueBuilder.durable(DLQ_REFUND_QUEUE).build(); }

    @Bean
    public Binding deadRefundBinding(){
        return BindingBuilder.bind(deadRefundQueue()).to(deadRefundExchange()).with(DLQ_REFUND_ROUTING_KEY);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ_PAYMENT_QUEUE).build();
    }

    @Bean
    public Queue deadEmailQueue() {
        return QueueBuilder.durable(DLQ_EMAIL_QUEUE).build();
    }

    @Bean
    public TopicExchange ticketExchange(){
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DLX_EXCHANGE_NAME);
    }

    @Bean
    public TopicExchange deadEmailExchange() {
        return new TopicExchange(DLX_EMAIL_EXCHANGE_NAME);
    }

    @Bean
    public TopicExchange emailExchange(){
        return new TopicExchange(EMAIL_EXCHANGE_NAME);
    }

    @Bean
    public Binding paymentBinding(Queue paymentQueue, TopicExchange ticketExchange){
        return BindingBuilder.bind(paymentQueue).to(ticketExchange).with(ROUTING_KEY);
    }

    @Bean
    public Binding emailBinding(Queue emailQueue, TopicExchange emailExchange){
        return BindingBuilder.bind(emailQueue).to(emailExchange).with(EMAIL_ROUTING_KEY);
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, TopicExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DLQ_ROUTING_KEY);
    }

    @Bean
    public Binding deadEmailBinding(Queue deadEmailQueue, TopicExchange deadEmailExchange){
        return BindingBuilder.bind(deadEmailQueue).to(deadEmailExchange).with(DLQ_EMAIL_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultClassMapper classMapper = new DefaultClassMapper();
        classMapper.setTrustedPackages("org.ticketf_backend.rabbitmq.message");
        converter.setClassMapper(classMapper);
        return converter;
    }
}
