package org.ticketf_backend.rabbitmq.worker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.rabbitmq.message.CartStandingMessage;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.OrderStatus;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartStandingExpirationWorkerTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CartStandingExpirationWorker worker;

    private CartStandingMessage createMessage(UUID cartId, Long eventId, Long eventSectorId, Integer quantity) {
        return new CartStandingMessage(UUID.randomUUID(), cartId, eventId, eventSectorId, quantity);
    }

    private String availableTicketsKey(Long eventId, Long eventSectorId) {
        return "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
    }

    @Test
    public void shouldReturnTicketsToSectorWhenCartHasNoOrder() {
        UUID cartId = UUID.randomUUID();
        CartStandingMessage message = createMessage(cartId, 1L, 5L, 3);
        String key = availableTicketsKey(1L, 5L);

        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.empty());
        when(redisTemplate.hasKey(key)).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        worker.expireCart(message);

        verify(valueOperations, times(1)).increment(key, 3);
        verify(eventPublisher, times(1)).publishEvent(any(SectorStandingBookedEvent.class));
    }

    @Test
    public void shouldSkipExpirationWhenOrderIsPending() {
        UUID cartId = UUID.randomUUID();
        CartStandingMessage message = createMessage(cartId, 1L, 5L, 2);

        Order order = mock(Order.class);
        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.of(order));

        worker.expireCart(message);

        verifyNoInteractions(redisTemplate, valueOperations);
    }

    @Test
    public void shouldSkipExpirationWhenOrderIsCancelled() {
        UUID cartId = UUID.randomUUID();
        CartStandingMessage message = createMessage(cartId, 1L, 5L, 4);

        Order order = mock(Order.class);
        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.of(order));

        worker.expireCart(message);

        verifyNoInteractions(redisTemplate, valueOperations);
    }

    @Test
    public void shouldSkipExpirationWhenOrderIsPaid() {
        UUID cartId = UUID.randomUUID();
        CartStandingMessage message = createMessage(cartId, 1L, 5L, 3);

        Order order = mock(Order.class);
        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.of(order));

        worker.expireCart(message);

        verifyNoInteractions(redisTemplate, valueOperations);
    }

    @Test
    public void shouldNotIncrementWhenAvailableTicketsKeyDoesNotExist() {
        UUID cartId = UUID.randomUUID();
        CartStandingMessage message = createMessage(cartId, 1L, 5L, 3);
        String key = availableTicketsKey(1L, 5L);

        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.empty());
        when(redisTemplate.hasKey(key)).thenReturn(false);

        worker.expireCart(message);

        verify(redisTemplate, never()).opsForValue();
        verifyNoInteractions(valueOperations);
    }
}
