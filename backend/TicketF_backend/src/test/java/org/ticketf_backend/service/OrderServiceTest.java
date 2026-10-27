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
import org.ticketf_backend.dto.CreateOrderDTO;
import org.ticketf_backend.event.OrderCreatedEvent;
import org.ticketf_backend.event.OrderExpiredEvent;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.User;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.repository.OrderItemRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.UserRepository;
import org.ticketf_backend.status.OrderStatus;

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
    private EventRepository eventRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventSectorRepository eventSectorRepository;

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
        UUID cartId = UUID.randomUUID();
        String cartKey = "cart:" + userId;

        CartSeatedItemRedisModel item = new CartSeatedItemRedisModel(100L, 10L);
        CartRedisModel cart = new CartRedisModel();
        cart.setCartId(cartId.toString());
        cart.setEventId(1L);
        cart.setTemporaryTotalAmount(BigDecimal.valueOf(150));
        cart.setSeatedItems(List.of(item));

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);
        ReflectionTestUtils.setField(user, "orders", new ArrayList<>());

        Event event = new Event();
        event.setEventId(1L);

        Order savedOrder = new Order();
        savedOrder.setOrderId(orderId);
        savedOrder.setCartId(cartId);
        savedOrder.setEvent(event);
        savedOrder.setUser(user);
        savedOrder.setTotalAmount(BigDecimal.valueOf(150));
        savedOrder.setStatus(OrderStatus.PENDING);

        String cartJson = "{\"eventId\":1,\"items\":[{\"eventSeatId\":100,\"seatId\":10}],\"temporaryTotalAmount\":150}";

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cartKey)).thenReturn(cartJson);
        when(objectMapper.readValue(cartJson, CartRedisModel.class)).thenReturn(cart);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        CreateOrderDTO createOrderDTO = orderService.createOrder(userId);

        assertNotNull(createOrderDTO);
        assertEquals(orderId, createOrderDTO.getOrderId());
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
        Event event = new Event();
        event.setEventId(1L);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setEvent(event);
        order.setStatus(OrderStatus.PENDING);
        ReflectionTestUtils.setField(order, "orderItems", Collections.emptyList());

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));

        orderService.expireOrder(orderId);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(publisher, times(1)).publishEvent(any(OrderExpiredEvent.class));
    }

    @Test
    public void shouldNotExpirePaidOrder() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(OrderStatus.PAID);

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));

        orderService.expireOrder(orderId);

        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(publisher, never()).publishEvent(any());
    }

    @Test
    public void shouldGetOrderByIdSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(user);
        order.setTotalAmount(BigDecimal.valueOf(100));
        order.setStatus(OrderStatus.PENDING);
        ReflectionTestUtils.setField(order, "orderItems", Collections.emptyList());

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        org.ticketf_backend.dto.OrderDTO result = orderService.getOrderById(orderId, userId);

        assertNotNull(result);
        assertEquals(orderId, result.getOrderId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertEquals(BigDecimal.valueOf(100), result.getTotalAmount());
        assertNotNull(result.getUserSummary());
        assertEquals(userId, result.getUserSummary().getUserId());
        assertEquals("John", result.getUserSummary().getFirstName());
        assertEquals("Doe", result.getUserSummary().getLastName());
        assertEquals("test@example.com", result.getUserSummary().getEmail());
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundOnGetOrderById() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> orderService.getOrderById(orderId, userId));
    }

    @Test
    public void shouldThrowExceptionWhenUserDoesNotOwnOrderOnGetOrderById() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        User owner = new User("owner@example.com", "pass", "Jane", "Doe");
        owner.setUserId(otherUserId);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(owner);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(IllegalAccessError.class, () -> orderService.getOrderById(orderId, userId));
    }

    @Test
    public void shouldGetUserOrdersSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID orderId1 = UUID.randomUUID();
        UUID orderId2 = UUID.randomUUID();

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);

        Order order1 = new Order();
        order1.setOrderId(orderId1);
        order1.setUser(user);
        order1.setStatus(OrderStatus.PAID);

        Order order2 = new Order();
        order2.setOrderId(orderId2);
        order2.setUser(user);
        order2.setStatus(OrderStatus.PENDING);

        when(orderRepository.findByUser_UserId(userId)).thenReturn(List.of(order1, order2));

        List<org.ticketf_backend.dto.OrderDTO> result = orderService.getUserOrders(userId);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(orderId1, result.get(0).getOrderId());
        assertEquals(orderId2, result.get(1).getOrderId());
    }
}
