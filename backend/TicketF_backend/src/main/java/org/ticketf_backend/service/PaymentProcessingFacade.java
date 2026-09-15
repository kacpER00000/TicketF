package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessingFacade {
    private final PaymentService paymentService;
    private final OrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final TicketService ticketService;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher publisher;

    @Transactional
    public void processPaymentSuccess(UUID paymentId, UUID orderId, UUID userId, Long eventId) {
        log.info("Processing payment success facade for paymentId: {}, orderId: {}, userId: {}", paymentId, orderId, userId);
        Order order =  orderRepository.findByIdWithItems(orderId).orElseThrow(() -> new NoSuchElementException("Order not found"));
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event not found"));
        if(!event.getEventStatus().equals(EventStatus.PUBLISHED)){
            log.warn("Event {} is not in PUBLISHED status during payment processing", eventId);
            throw new IllegalStateException("Event is not published");
        }
        paymentService.changePaymentStatus(paymentId, PaymentStatus.PAID);
        order.setStatus(OrderStatus.PAID);
        
        List<Ticket> tickets = new ArrayList<>();
        List<OrderItem> orderItems = order.getOrderItems();
        if (!orderItems.isEmpty()) {
            List<EventSeat> eventSeats = orderItems.stream().map(OrderItem::getEventSeat).toList();
            List<String> keysToDelete = new ArrayList<>();
            for (EventSeat eventSeat : eventSeats) {
                if (eventSeat.getStatus() == EventSeatStatus.UNAVAILABLE) {
                    log.error("Seat {} is UNAVAILABLE during ticket generation for orderId: {}", eventSeat.getId(), orderId);
                    throw new IllegalStateException("Some items in your cart have been withdrawn from sale.");
                }
                keysToDelete.add("lock:event:" + eventSeat.getEvent().getEventId() + ":seat:" + eventSeat.getSeat().getSeatId());
                eventSeat.setStatus(EventSeatStatus.SOLD);
                Long seatId = eventSeat.getSeat().getSeatId();
                tickets.add(ticketService.createTicket(userId, orderId, eventSeat.getId()));
                publisher.publishEvent(new SeatLockedEvent(eventId, seatId));
            }
            redisTemplate.delete(keysToDelete);
        }
        String orderKey = "order:" + orderId;
        redisTemplate.delete(orderKey);
        log.info("Payment success processing completed. Created {} tickets.", tickets.size());
    }
}
