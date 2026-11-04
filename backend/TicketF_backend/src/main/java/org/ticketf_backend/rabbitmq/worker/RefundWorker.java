package org.ticketf_backend.rabbitmq.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.message.RefundPaymentMessage;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.TicketRepository;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.TicketStatus;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefundWorker {
    private final OrderRepository orderRepository;
    private final TicketRepository ticketRepository;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher  applicationEventPublisher;


    @Transactional
    @RabbitListener(queues = RabbitMQConfig.REFUND_QUEUE)
    public void processRefund(RefundPaymentMessage refundPaymentMessage) {
        log.info("Received RefundPaymentMessage from queue: {}", refundPaymentMessage);
        Order order = orderRepository.findByIdWithEventAndItems(refundPaymentMessage.getOrderId()).orElseThrow(() -> new RuntimeException("Order with id " + refundPaymentMessage.getOrderId() + " not found"));
        if(order.getStatus().equals(OrderStatus.CANCELLED)) {
            log.info("Order {} is already cancelled, skipping refund worker.", order.getOrderId());
            return;
        }
        order.setStatus(OrderStatus.CANCELLED);
        Event event = order.getEvent();
        List<Ticket> tickets = ticketRepository.findAllByOrder_OrderId(order.getOrderId());
        for (Ticket ticket : tickets) {
            ticket.setStatus(TicketStatus.INVALID);
        }
        log.info("Invalidated {} tickets",  tickets.size());
        List<OrderItem> orderItems = order.getOrderItems();
        List<OrderItem> seatedOrderItems = orderItems.stream().filter(oi -> Objects.nonNull(oi.getEventSeat())).toList();
        List<OrderItem> standingOrderItems = orderItems.stream().filter(oi -> Objects.nonNull(oi.getEventSector())).toList();

        for(OrderItem seatedItem : seatedOrderItems) {
            EventSeat eventSeat = seatedItem.getEventSeat();
            eventSeat.setStatus(EventSeatStatus.FREE);
            EventSector seatSector = eventSeat.getEventSector();
            seatSector.setAvailableTickets(seatSector.getAvailableTickets() + 1);
            applicationEventPublisher.publishEvent(new SeatUnlockedEvent(event.getEventId(), eventSeat.getId()));
        }

        for(OrderItem standingItem : standingOrderItems) {
            EventSector eventSector = standingItem.getEventSector();
            String availableTicketsKey = "event:" + event.getEventId() + ":eventSectorId:" + eventSector.getEventSectorId() + ":availableTickets";
            if(!redisTemplate.hasKey(availableTicketsKey)) {
                log.error("Key {} not in Redis", availableTicketsKey);
                throw new RuntimeException("Number of available tickers for event " + event.getEventId() + ", eventSectorId " + eventSector.getEventSectorId() + " not in Redis");
            }
            Long updatedAvailable = redisTemplate.opsForValue().increment(availableTicketsKey, standingItem.getQuantity());
            eventSector.setAvailableTickets(eventSector.getAvailableTickets() + standingItem.getQuantity());
            applicationEventPublisher.publishEvent(new SectorStandingBookedEvent(event.getEventId(), eventSector.getEventSectorId(), updatedAvailable.intValue()));
        }
    }
}
