package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.TicketRepository;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventSectorRepository eventSectorRepository;

    @InjectMocks
    private TicketService ticketService;

    @Test
    @SuppressWarnings("unchecked")
    public void shouldCreateTicketSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;
        Long eventSectorId = 50L;

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(user);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);

        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(eventSectorId);

        Map<Long, Integer> sectorQuantities = Map.of(eventSectorId, 2);
        List<Long> seatIds = List.of(eventSeatId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(eventSectorRepository.findAllById(sectorQuantities.keySet())).thenReturn(List.of(eventSector));
        when(eventSeatRepository.findAllById(seatIds)).thenReturn(List.of(eventSeat));
        when(ticketRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        long result = ticketService.createTicket(userId, orderId, sectorQuantities, seatIds);

        assertEquals(3L, result);

        ArgumentCaptor<List<Ticket>> ticketsCaptor = ArgumentCaptor.forClass(List.class);
        verify(ticketRepository).saveAll(ticketsCaptor.capture());

        List<Ticket> captured = ticketsCaptor.getValue();
        assertEquals(3, captured.size());
        assertEquals(2, captured.stream().filter(t -> eventSector.equals(t.getEventSector())).count());
        assertEquals(1, captured.stream().filter(t -> eventSeat.equals(t.getEventSeat())).count());
        assertTrue(captured.stream().allMatch(t -> order.equals(t.getOrder())));
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundForTicketCreation() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () ->
                ticketService.createTicket(userId, orderId, Collections.emptyMap(), List.of(eventSeatId))
        );
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    public void shouldThrowExceptionWhenUserDoesNotOwnOrder() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Long eventSeatId = 100L;

        User otherUser = new User("other@example.com", "pass", "Jane", "Doe");
        otherUser.setUserId(otherUserId);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(otherUser);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(AccessDeniedException.class, () ->
                ticketService.createTicket(userId, orderId, Collections.emptyMap(), List.of(eventSeatId))
        );
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    public void shouldThrowExceptionWhenSectorsAndSeatsAreEmpty() {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        User user = new User("test@example.com", "pass", "John", "Doe");
        user.setUserId(userId);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(user);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () ->
                ticketService.createTicket(userId, orderId, Collections.emptyMap(), Collections.emptyList())
        );
        verify(ticketRepository, never()).saveAll(anyList());
    }
}
