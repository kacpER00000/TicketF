package org.ticketf_backend.rabbitmq.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.CartStandingMessage;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartStandingExpirationEventPublisher {
    private final RabbitTemplate rabbitTemplate;
    public void sendCartStandingExpireEvent(UUID userId, UUID cartId, Long eventId, Long eventSectorId, Integer quantity) {
        CartStandingMessage cartStandingMessage = new CartStandingMessage(userId, cartId, eventId, eventSectorId, quantity);
        rabbitTemplate.convertAndSend(RabbitMQConfig.CART_STANDING_TTL_EXCHANGE_NAME, RabbitMQConfig.CART_STANDING_TTL_ROUTING_KEY, cartStandingMessage);
    }
}
