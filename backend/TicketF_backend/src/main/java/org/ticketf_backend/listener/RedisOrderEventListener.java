package org.ticketf_backend.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.ticketf_backend.event.OrderCreatedEvent;
import org.ticketf_backend.event.OrderExpiredEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisOrderEventListener {
    private final StringRedisTemplate stringRedisTemplate;
    private final ApplicationEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Handling OrderCreatedEvent for orderId: {}, userId: {}", event.getOrderId(), event.getUserId());
        String loggedUserCartKey = "cart:" + event.getUserId();
        stringRedisTemplate.delete(loggedUserCartKey);

        String orderKey = "order:" + event.getOrderId();
        stringRedisTemplate.opsForValue().set(orderKey, orderKey, Duration.ofMinutes(15));

        if (event.getItems() != null) {
            for (CartSeatedItemRedisModel item : event.getItems()) {
                String oldLockKey = "lock:event:" + event.getEventId() + ":seat:" + item.getSeatId();
                stringRedisTemplate.persist(oldLockKey);
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderExpired(OrderExpiredEvent event) {
        log.info("Handling OrderExpiredEvent for orderId: {}", event.getOrderId());
        String orderKey = "order:" + event.getOrderId();
        stringRedisTemplate.delete(orderKey);

        if (event.getEventSeats() != null) {
            List<String> keysToDelete = new ArrayList<>();
            for (EventSeat eventSeat : event.getEventSeats()) {
                Long eventId = eventSeat.getEvent().getEventId();
                Long seatId = eventSeat.getSeat().getSeatId();
                String seatLockKey = "lock:event:" + eventId + ":seat:" + seatId;
                keysToDelete.add(seatLockKey);
                publisher.publishEvent(new SeatUnlockedEvent(eventId, seatId));
            }
            if (!keysToDelete.isEmpty()) {
                stringRedisTemplate.delete(keysToDelete);
            }
        }
    }
}
