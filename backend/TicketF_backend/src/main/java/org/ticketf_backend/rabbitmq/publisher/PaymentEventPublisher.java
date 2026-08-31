package org.ticketf_backend.rabbitmq.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentEventPublisher {
    private final RabbitTemplate rabbitTemplate;

    public void sendPaymentEvent(UUID orderId, UUID paymentId, String eventStripeId, UUID userId, Long eventId) {
        log.info("Publishing payment event to RabbitMQ for orderId: {}, paymentId: {}", orderId, paymentId);
        PaymentMessage paymentMessage = new PaymentMessage(userId,eventId,orderId,paymentId,eventStripeId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME,RabbitMQConfig.ROUTING_KEY,paymentMessage);
    }
}
