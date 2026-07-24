package org.ticketf_backend.rabbitmq.publisher;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentEventPublisher {
    private final RabbitTemplate rabbitTemplate;

    public void sendPaymentEvent(UUID orderId, UUID paymentId, String eventStripeId, UUID userId) {
        PaymentMessage paymentMessage = new PaymentMessage(userId,orderId,paymentId,eventStripeId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME,RabbitMQConfig.ROUTING_KEY,paymentMessage);
    }
}
