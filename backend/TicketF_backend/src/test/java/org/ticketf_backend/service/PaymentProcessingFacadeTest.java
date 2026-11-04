package org.ticketf_backend.service;

import com.stripe.exception.StripeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentProcessingFacadeTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventSectorRepository eventSectorRepository;

    @Mock
    private TicketService ticketService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ApplicationEventPublisher publisher;

    @InjectMocks
    private PaymentProcessingFacade paymentProcessingFacade;

    @Test
    public void shouldProcessPaymentSuccessSuccessfully() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;
        Long eventSectorId = 50L;

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Seat seat = new Seat();
        seat.setSeatId(seatId);

        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(eventSectorId);
        eventSector.setPrice(BigDecimal.valueOf(100));
        eventSector.setAvailableTickets(100);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setSeat(seat);
        eventSeat.setEventSector(eventSector);
        eventSeat.setStatus(EventSeatStatus.FREE);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(OrderStatus.PENDING);
        OrderItem orderItem = new OrderItem(order,eventSeat, BigDecimal.valueOf(100));
        ReflectionTestUtils.setField(order, "orderItems", List.of(orderItem));

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(ticketService.createTicket(userId, orderId, Collections.emptyMap(), List.of(eventSeatId))).thenReturn(1L);

        paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId);

        assertEquals(EventSeatStatus.SOLD, eventSeat.getStatus());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(99, eventSector.getAvailableTickets());
        verify(paymentService, times(1)).changePaymentStatus(paymentId, PaymentStatus.PAID);
        verify(publisher, times(1)).publishEvent(any(SeatLockedEvent.class));
        verify(ticketService, times(1)).createTicket(userId, orderId, Collections.emptyMap(), List.of(eventSeatId));
    }

    @Test
    public void shouldProcessPaymentSuccessWithStandingSectorSuccessfully() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 50L;
        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.PUBLISHED);

        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(eventSectorId);
        eventSector.setPrice(BigDecimal.valueOf(100));
        eventSector.setAvailableTickets(100);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(OrderStatus.PENDING);
        OrderItem orderItem = new OrderItem(order, eventSector, 3, BigDecimal.valueOf(100));
        ReflectionTestUtils.setField(order, "orderItems", List.of(orderItem));

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(redisTemplate.hasKey(availableTicketsKey)).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(availableTicketsKey)).thenReturn("97");
        when(ticketService.createTicket(userId, orderId, Map.of(eventSectorId, 3), Collections.emptyList())).thenReturn(3L);

        paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId);

        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(97, eventSector.getAvailableTickets());
        verify(paymentService, times(1)).changePaymentStatus(paymentId, PaymentStatus.PAID);
        verify(publisher, times(1)).publishEvent(any(SectorStandingBookedEvent.class));
        verify(ticketService, times(1)).createTicket(userId, orderId, Map.of(eventSectorId, 3), Collections.emptyList());
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId)
        );
    }

    @Test
    public void shouldThrowExceptionWhenEventNotFoundOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 99L;

        Order order = new Order();
        order.setOrderId(orderId);

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId)
        );
    }

    @Test
    public void shouldThrowExceptionWhenEventNotPublishedOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        Order order = new Order();
        order.setOrderId(orderId);

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.DRAFT);

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId)
        );
    }

    @Test
    public void shouldThrowExceptionWhenSeatIsUnavailableOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.PUBLISHED);

        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(50L);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setEventSector(eventSector);
        eventSeat.setStatus(EventSeatStatus.UNAVAILABLE);

        Order order = new Order();
        order.setOrderId(orderId);
        OrderItem orderItem = new OrderItem(order, eventSeat, BigDecimal.valueOf(100));
        ReflectionTestUtils.setField(order, "orderItems", List.of(orderItem));

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId)
        );
    }

    @Test
    public void shouldProcessRefundWhenOrderItemsAreEmpty() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Order order = new Order();
        order.setOrderId(orderId);
        ReflectionTestUtils.setField(order, "orderItems", Collections.emptyList());

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId);

        verify(paymentService, times(1)).processRefund(paymentId, userId);
        verify(paymentService, never()).changePaymentStatus(any(), any());
    }
}
