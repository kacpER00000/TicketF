package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.status.EventStatus;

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
    private OrderService orderService;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private TicketService ticketService;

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
        eventSeat.setStatus("FREE");

        CartItemRedisModel item = new CartItemRedisModel(eventSeatId, seatId);
        CartRedisModel cart = new CartRedisModel();
        cart.setEventId(eventId);
        cart.setItems(List.of(item));

        Ticket ticket = new Ticket();

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));
        when(ticketService.createTicket(userId, orderId, eventSeatId)).thenReturn(ticket);

        List<Ticket> createdTickets = paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, cart);

        assertEquals(1, createdTickets.size());
        assertEquals("SOLD", eventSeat.getStatus());
        verify(paymentService, times(1)).changePaymentStatus(paymentId, "PAID");
        verify(orderService, times(1)).changeOrderStatus(orderId, "PAID");
        verify(publisher, times(1)).publishEvent(any(SeatLockedEvent.class));
    }

    @Test
    public void shouldThrowExceptionWhenEventNotFoundOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CartRedisModel cart = new CartRedisModel();
        cart.setEventId(99L);

        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, cart)
        );
    }

    @Test
    public void shouldThrowExceptionWhenEventNotPublishedOnPaymentSuccess() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        Event event = new Event();
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.DRAFT);

        CartRedisModel cart = new CartRedisModel();
        cart.setEventId(eventId);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, cart)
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
        eventSeat.setStatus("UNAVAILABLE");

        CartItemRedisModel item = new CartItemRedisModel(eventSeatId, 10L);
        CartRedisModel cart = new CartRedisModel();
        cart.setEventId(eventId);
        cart.setItems(List.of(item));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));

        assertThrows(IllegalStateException.class, () ->
                paymentProcessingFacade.processPaymentSuccess(paymentId, orderId, userId, cart)
        );
    }
}
