package org.ticketf_backend.service;

import com.stripe.exception.StripeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.publisher.RefundPublisher;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.util.*;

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
    public void processPaymentSuccess(UUID paymentId, UUID orderId, UUID userId, Long eventId) throws StripeException {
        log.info("Processing payment success facade for paymentId: {}, orderId: {}, userId: {}", paymentId, orderId, userId);
        Order order =  orderRepository.findByIdWithItems(orderId).orElseThrow(() -> new NoSuchElementException("Order not found"));
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event not found"));
        if(!event.getEventStatus().equals(EventStatus.PUBLISHED)){
            log.warn("Event {} is not in PUBLISHED status during payment processing", eventId);
            throw new IllegalStateException("Event is not published");
        }
        List<OrderItem> orderItems = order.getOrderItems();
        if(!orderItems.isEmpty()){
            paymentService.changePaymentStatus(paymentId, PaymentStatus.PAID);
            order.setStatus(OrderStatus.PAID);
            List<Long> eventSeatIds = new ArrayList<>();
            if (!orderItems.isEmpty()) {
                List<EventSeat> eventSeats = orderItems.stream().map(OrderItem::getEventSeat).filter(Objects::nonNull).toList();
                if(!eventSeats.isEmpty()){
                    List<String> keysToDelete = new ArrayList<>();
                    for (EventSeat eventSeat : eventSeats) {
                        if (eventSeat.getStatus() == EventSeatStatus.UNAVAILABLE) {
                            log.error("Seat {} is UNAVAILABLE during ticket generation for orderId: {}", eventSeat.getId(), orderId);
                            throw new IllegalStateException("Some items in your cart have been withdrawn from sale.");
                        }
                        Long eventSeatId = eventSeat.getId();
                        eventSeatIds.add(eventSeatId);
                        keysToDelete.add("lock:event:" + eventId + ":seat:" + eventSeatId);
                        eventSeat.setStatus(EventSeatStatus.SOLD);
                        EventSector eventSector = eventSeat.getEventSector();
                        eventSector.setAvailableTickets(eventSector.getAvailableTickets() - 1);

                        publisher.publishEvent(new SeatLockedEvent(eventId, eventSeatId));
                    }
                    redisTemplate.delete(keysToDelete);
                }
                List<OrderItem> sectorOrderItems = order.getOrderItems().stream()
                        .filter(item -> item.getEventSector() != null)
                        .toList();
                Map<Long, Integer> eventSectorQuantities = new HashMap<>();
                if(!sectorOrderItems.isEmpty()){
                    for (OrderItem orderItem : sectorOrderItems) {
                        EventSector eventSector = orderItem.getEventSector();
                        Long eventSectorId = eventSector.getEventSectorId();
                        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
                        log.info("Checking Redis key: '{}'", availableTicketsKey);
                        log.info("Key exists: {}", redisTemplate.hasKey(availableTicketsKey));
                        if(!redisTemplate.hasKey(availableTicketsKey)){
                            log.warn("No number of available tickets for event {}, event sector {}", eventId, eventSectorId);
                            throw new IllegalStateException("No number of available tickets for event sector: " + eventSector.getEventSectorId());
                        }
                        eventSectorQuantities.merge(eventSectorId, orderItem.getQuantity(), Integer::sum);
                        Integer currentAvailableTickets = Integer.parseInt(Objects.requireNonNull(redisTemplate.opsForValue().get(availableTicketsKey)));
                        eventSector.setAvailableTickets(currentAvailableTickets);
                        publisher.publishEvent(new SectorStandingBookedEvent(eventId, eventSector.getEventSectorId(), currentAvailableTickets));
                    }
                }
                long createdTickets = ticketService.createTicket(userId, orderId, eventSectorQuantities, eventSeatIds);
                String orderKey = "order:" + orderId;
                redisTemplate.delete(orderKey);
                log.info("Payment success processing completed. Created {} tickets.", createdTickets);
            }
            return;
        }
        paymentService.processRefund(paymentId, userId);
        log.info("Order failed. Content of cart is empty");
    }
}
