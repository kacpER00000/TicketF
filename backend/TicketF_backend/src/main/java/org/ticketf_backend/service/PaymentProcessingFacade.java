package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.model.CartRedisModel;
import org.ticketf_backend.model.SeatRedisModel;
import org.ticketf_backend.model.Ticket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentProcessingFacade {
    private final PaymentService paymentService;
    private final OrderService orderService;
    private final EventSeatService eventSeatService;
    private final TicketService ticketService;

    @Transactional
    public List<Ticket> processPaymentSuccess(UUID paymentId, UUID orderId, UUID userId, CartRedisModel cart) {
        paymentService.changePaymentStatus(paymentId, "PAID");
        orderService.changeOrderStatus(orderId, "PAID");
        
        List<Ticket> tickets = new ArrayList<>();
        if (cart != null && cart.getReservedSeats() != null) {
            for (SeatRedisModel seatRedis : cart.getReservedSeats()) {
                eventSeatService.updateStatus(seatRedis.getEventSeatId(), "SOLD");
                tickets.add(ticketService.createTicket(userId, orderId, seatRedis.getEventSeatId()));
            }
        }
        return tickets;
    }
}
