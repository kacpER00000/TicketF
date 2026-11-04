package org.ticketf_backend.rabbitmq.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.RefundPaymentMessage;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefundPublisher {
    private final RabbitTemplate rabbitTemplate;
    public void publishRefundPayment(UUID orderId) {
        log.info("Publishing refund payment for orderId: {}", orderId);
        RefundPaymentMessage refundPaymentMessage = new RefundPaymentMessage(orderId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.REFUND_EXCHANGE_NAME,RabbitMQConfig.REFUND_ROUTING_KEY, refundPaymentMessage);
    }
}
