package org.ticketf_backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.event.OrderCreatedEvent;
import org.ticketf_backend.event.OrderExpiredEvent;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.User;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.OrderItemRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.UserRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ApplicationEventPublisher publisher;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private OrderService orderService;

    @Test
    public void shouldCreateOrderSuccessfully() throws Exception {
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

        String cartJson = "{\"eventId\":1,\"items\":[{\"eventSeatId\":100,\"seatId\":10}],\"temporaryTotalAmount\":150}";

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cartKey)).thenReturn(cartJson);
        when(objectMapper.readValue(cartJson, CartRedisModel.class)).thenReturn(cart);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderDTO orderDTO = orderService.createOrder(userId);

        assertNotNull(orderDTO);
        assertEquals(orderId, orderDTO.getOrderId());
        verify(publisher, times(1)).publishEvent(any(OrderCreatedEvent.class));
    }

    @Test
    public void shouldThrowExceptionWhenCartDoesNotExistInRedisOnOrderCreate() {
        UUID userId = UUID.randomUUID();
        String cartKey = "cart:" + userId;
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cartKey)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(userId));

        verify(orderRepository, never()).save(any());
    }

    @Test
    public void shouldExpirePendingOrderSuccessfully() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PENDING");
        ReflectionTestUtils.setField(order, "orderItems", Collections.emptyList());

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));

        orderService.expireOrder(orderId);

        assertEquals("CANCELLED", order.getStatus());
        verify(publisher, times(1)).publishEvent(any(OrderExpiredEvent.class));
    }

    @Test
    public void shouldNotExpirePaidOrder() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PAID");

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));

        orderService.expireOrder(orderId);

        assertEquals("PAID", order.getStatus());
        verify(publisher, never()).publishEvent(any());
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

        assertDoesNotThrow(() -> orderService.changeOrderStatus(orderId, "CANCELLED"));
        assertEquals("CANCELLED", order.getStatus());
    }

    @Test
    public void shouldSkipStatusChangeWhenOrderAlreadyPaid() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus("PAID");

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> orderService.changeOrderStatus(orderId, "CANCELLED"));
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
