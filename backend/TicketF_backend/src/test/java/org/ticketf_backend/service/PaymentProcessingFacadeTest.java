package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.util.List;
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
    private TicketService ticketService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ApplicationEventPublisher publisher;

    @InjectMocks
    private PaymentProcessingFacade paymentProcessingFacade;

    @Test
    public void shouldProcessPaymentSuccessSuccessfully() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Seat seat = new Seat();
        seat.setSeatId(seatId);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setSeat(seat);
        eventSeat.setStatus(EventSeatStatus.FREE);
        eventSeat.setEvent(event);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(OrderStatus.PENDING);
        OrderItem orderItem = new OrderItem(order, eventSeat);
        ReflectionTestUtils.setField(order, "orderItems", List.of(orderItem));

        Ticket ticket = new Ticket();

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(ticketService.createTicket(userId, orderId, eventSeatId)).thenReturn(ticket);

        paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId);

        assertEquals(EventSeatStatus.SOLD, eventSeat.getStatus());
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(paymentService, times(1)).changePaymentStatus(paymentId, PaymentStatus.PAID);
        verify(publisher, times(1)).publishEvent(any(SeatLockedEvent.class));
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

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setStatus(EventSeatStatus.UNAVAILABLE);

        Order order = new Order();
        order.setOrderId(orderId);
        OrderItem orderItem = new OrderItem(order, eventSeat);
        ReflectionTestUtils.setField(order, "orderItems", List.of(orderItem));

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, eventId)
        );
    }
}
