package org.ticketf_backend.rabbitmq.publisher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.rabbitmq.message.CartStandingMessage;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class CartStandingExpirationEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private CartStandingExpirationEventPublisher publisher;

    @Test
    public void shouldSendCartStandingMessageToTtlExchange() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();

        publisher.sendCartStandingExpireEvent(userId, cartId, 1L, 5L, 3);

        ArgumentCaptor<CartStandingMessage> captor = ArgumentCaptor.forClass(CartStandingMessage.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.CART_STANDING_TTL_EXCHANGE_NAME),
                eq(RabbitMQConfig.CART_STANDING_TTL_ROUTING_KEY),
                captor.capture()
        );
        CartStandingMessage sent = captor.getValue();
        assertEquals(userId, sent.getUserId());
        assertEquals(cartId, sent.getCartId());
        assertEquals(1L, sent.getEventId());
        assertEquals(5L, sent.getEventSectorId());
        assertEquals(3, sent.getQuantity());
    }
}
