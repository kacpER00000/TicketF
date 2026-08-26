package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.TicketRepository;
import org.ticketf_backend.repository.UserRepository;

import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @InjectMocks
    private TicketService ticketService;

    @Test
    public void shouldCreateTicketSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);
        ReflectionTestUtils.setField(user, "tickets", new ArrayList<>());

        Order order = new Order();
        order.setOrderId(orderId);
        ReflectionTestUtils.setField(order, "tickets", new ArrayList<>());

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        ReflectionTestUtils.setField(eventSeat, "tickets", new ArrayList<>());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));

        UUID ticketId = UUID.randomUUID();
        Ticket savedTicket = new Ticket();
        ReflectionTestUtils.setField(savedTicket, "ticketId", ticketId);
        savedTicket.setOwner(user);
        savedTicket.setOrder(order);
        savedTicket.setEventSeat(eventSeat);

        when(ticketRepository.save(any(Ticket.class))).thenReturn(savedTicket);

        Ticket result = ticketService.createTicket(userId, orderId, eventSeatId);

        assertNotNull(result);
        assertEquals(ticketId, result.getTicketId());
        assertEquals(user, result.getOwner());
        assertEquals(order, result.getOrder());
        assertEquals(eventSeat, result.getEventSeat());

        ArgumentCaptor<Ticket> ticketCaptor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(ticketCaptor.capture());

        Ticket captured = ticketCaptor.getValue();
        assertEquals(user, captured.getOwner());
        assertEquals(order, captured.getOrder());
        assertEquals(eventSeat, captured.getEventSeat());
    }

    @Test
    public void shouldThrowExceptionWhenUserNotFoundForTicketCreation() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> ticketService.createTicket(userId, orderId, eventSeatId));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundForTicketCreation() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        User user = new User("test@example.com", "pass", "John", "Doe");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> ticketService.createTicket(userId, orderId, eventSeatId));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    public void shouldThrowExceptionWhenEventSeatNotFoundForTicketCreation() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        User user = new User("test@example.com", "pass", "John", "Doe");
        Order order = new Order();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> ticketService.createTicket(userId, orderId, eventSeatId));
        verify(ticketRepository, never()).save(any());
    }
}
