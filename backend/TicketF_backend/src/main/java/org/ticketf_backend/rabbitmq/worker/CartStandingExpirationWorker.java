package org.ticketf_backend.rabbitmq.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.rabbitmq.message.CartStandingMessage;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.status.OrderStatus;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartStandingExpirationWorker {
    private final OrderRepository orderRepository;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher publisher;
    @Transactional
    @RabbitListener(queues = RabbitMQConfig.DLQ_CART_STANDING_QUEUE)
    public void expireCart(CartStandingMessage message) {
        Optional<Order> optionalOrder = orderRepository.findByCartId(message.getCartId());
        if (optionalOrder.isPresent()) {
            log.info("Order for cart {} exists. Skipping expiration.", message.getCartId());
            return;
        }
        String availableTicketsKey = "event:" + message.getEventId() + ":eventSectorId:" + message.getEventSectorId() + ":availableTickets";
        if(!redisTemplate.hasKey(availableTicketsKey)){
            log.warn("No number of available tickets for event sector {}", message.getEventSectorId());
            return;
        }
        Long currentQuantity = redisTemplate.opsForValue().increment(availableTicketsKey, message.getQuantity());
        log.info("Expired cart {}. Returned {} standing tickets to sector {}",
                message.getCartId(), message.getQuantity(), message.getEventSectorId());
        log.info("Publishing SectorStandingBookedEvent for eventId: {}, eventSectorId: {}", message.getEventId(), message.getEventSectorId());
        publisher.publishEvent(new SectorStandingBookedEvent(message.getEventId(), message.getEventSectorId(), Math.toIntExact(currentQuantity)));
    }
}
