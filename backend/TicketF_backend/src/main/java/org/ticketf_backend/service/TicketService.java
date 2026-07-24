package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.TicketRepository;
import org.ticketf_backend.repository.UserRepository;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final EventSeatRepository eventSeatRepository;
    @Transactional
    public Ticket createTicket(UUID userId, UUID orderId, Long eventSeatId){
        User user = userRepository.findById(userId).orElseThrow(() -> new NoSuchElementException("User not found"));
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order not found"));
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId).orElseThrow(() -> new NoSuchElementException("Event seat not found"));
        Ticket newTicket = new Ticket();
        newTicket.setOwner(user);
        newTicket.setEventSeat(eventSeat);
        newTicket.setOrder(order);
        user.addTicket(newTicket);
        order.addTicket(newTicket);
        eventSeat.addTicket(newTicket);
        return ticketRepository.save(newTicket);
    }


}
