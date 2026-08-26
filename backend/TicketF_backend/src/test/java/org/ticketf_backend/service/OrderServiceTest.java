package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.User;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.UserRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private OrderService orderService;

    @Test
    public void shouldCreateOrderSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String cartKey = "cart:" + userId;

        CartItemRedisModel item = new CartItemRedisModel(100L, 10L);
        CartRedisModel cart = new CartRedisModel();
        cart.setEventId(1L);
        cart.setTemporaryTotalAmount(BigDecimal.valueOf(150));
        cart.setItems(List.of(item));

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);
        ReflectionTestUtils.setField(user, "orders", new ArrayList<>());

        Order savedOrder = new Order();
        savedOrder.setOrderId(orderId);
        savedOrder.setUser(user);
        savedOrder.setTotalAmount(BigDecimal.valueOf(150));
        savedOrder.setStatus("PENDING");

        when(redisTemplate.hasKey(cartKey)).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cartKey)).thenReturn(cart);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderDTO orderDTO = orderService.createOrder(userId);

        assertNotNull(orderDTO);
        assertEquals(orderId, orderDTO.getOrderId());
        verify(redisTemplate, times(1)).expire(eq(cartKey), any(Duration.class));
        verify(redisTemplate, times(1)).expire(eq("lock:event:1:seat:10"), any(Duration.class));
    }

    @Test
    public void shouldThrowExceptionWhenCartDoesNotExistInRedisOnOrderCreate() {
        UUID userId = UUID.randomUUID();
        String cartKey = "cart:" + userId;
        when(redisTemplate.hasKey(cartKey)).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(userId));

        verify(orderRepository, never()).save(any());
    }

    @Test
    public void shouldThrowExceptionWhenCartObjectIsNullOnOrderCreate() {
        UUID userId = UUID.randomUUID();
        String cartKey = "cart:" + userId;
        when(redisTemplate.hasKey(cartKey)).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cartKey)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(userId));
    }

    @Test
    public void shouldChangeOrderStatusToPaid() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PENDING");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> orderService.changeOrderStatus(orderId, "PAID"));
        assertEquals("PAID", order.getStatus());
    }

    @Test
    public void shouldChangeOrderStatusToCanceled() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PENDING");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> orderService.changeOrderStatus(orderId, "CANCELED"));
        assertEquals("CANCELED", order.getStatus());
    }

    @Test
    public void shouldSkipStatusChangeWhenOrderAlreadyPaid() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PAID");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> orderService.changeOrderStatus(orderId, "CANCELED"));
        assertEquals("PAID", order.getStatus());
    }

    @Test
    public void shouldThrowExceptionWhenInvalidOrderStatusProvided() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PENDING");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(IllegalArgumentException.class, () -> orderService.changeOrderStatus(orderId, "INVALID_STATUS"));
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundOnStatusChange() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> orderService.changeOrderStatus(orderId, "PAID"));
    }
}
