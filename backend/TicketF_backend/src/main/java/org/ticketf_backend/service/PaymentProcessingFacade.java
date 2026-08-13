package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.repository.EventSeatRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentProcessingFacade {
    private final PaymentService paymentService;
    private final OrderService orderService;
    private final EventSeatRepository eventSeatRepository;
    private final TicketService ticketService;
    private final ApplicationEventPublisher publisher;

    @Transactional
    public List<Ticket> processPaymentSuccess(UUID paymentId, UUID orderId, UUID userId, CartRedisModel cart) {
        paymentService.changePaymentStatus(paymentId, "PAID");
        orderService.changeOrderStatus(orderId, "PAID");
        
        List<Ticket> tickets = new ArrayList<>();
        if (cart != null && cart.getReservedSeats() != null) {
            List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getReservedSeats());

            for (EventSeat eventSeat : eventSeats) {
                eventSeat.setStatus("SOLD");
                Long seatId = eventSeat.getSeat().getSeatId();
                tickets.add(ticketService.createTicket(userId, orderId, eventSeat.getId()));
                publisher.publishEvent(new SeatLockedEvent(cart.getEventId(), seatId));
            }
        }
        return tickets;
    }
}
