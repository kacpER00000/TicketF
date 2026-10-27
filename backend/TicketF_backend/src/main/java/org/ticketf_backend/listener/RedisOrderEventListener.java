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
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisOrderEventListener {
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Handling OrderCreatedEvent for orderId: {}, userId: {}", event.getOrderId(), event.getUserId());
        String loggedUserCartKey = "cart:" + event.getUserId();
        redisTemplate.delete(loggedUserCartKey);

        String orderKey = "order:" + event.getOrderId();
        redisTemplate.opsForValue().set(orderKey, orderKey, Duration.ofMinutes(15));

        if (event.getItems() != null) {
            for (CartSeatedItemRedisModel item : event.getItems()) {
                String oldLockKey = "lock:event:" + event.getEventId() + ":seat:" + item.getEventSeatId();
                redisTemplate.persist(oldLockKey);
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderExpired(OrderExpiredEvent event) {
        log.info("Handling OrderExpiredEvent for orderId: {}", event.getOrderId());
        String orderKey = "order:" + event.getOrderId();
        redisTemplate.delete(orderKey);
        Long eventId = event.getEventId();
        if(event.getEventSeats() != null){
            unlockSeated(eventId, event.getEventSeats());
        }
        if(event.getEventSectors() != null){
            unlockStanding(eventId, event.getEventSectors());
        }
    }

    private void unlockSeated(Long eventId, List<EventSeat> eventSeats) {
        List<String> keysToDelete = new ArrayList<>();
        for (EventSeat eventSeat : eventSeats) {
            Long eventSeatId = eventSeat.getId();
            String seatLockKey = "lock:event:" + eventId + ":seat:" + eventSeatId;
            keysToDelete.add(seatLockKey);
            publisher.publishEvent(new SeatUnlockedEvent(eventId, eventSeatId));
        }
        if (!keysToDelete.isEmpty()) {
            redisTemplate.delete(keysToDelete);
        }
    }

    private void unlockStanding(Long eventId, List<EventSector> eventSectors) {
        Map<Long, Integer> eventSectorQuantities = new HashMap<>();
        for(EventSector eventSector : eventSectors) {
            Long eventSectorId = eventSector.getEventSectorId();
            Integer quantity = eventSectorQuantities.computeIfAbsent(eventSectorId, k -> 0);
            eventSectorQuantities.put(eventSectorId, quantity + 1);
        }
        for(Long eventSectorId : eventSectorQuantities.keySet()) {
            String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
            if(!redisTemplate.hasKey(availableTicketsKey)){
                log.warn("No number of available tickets for event sector {}", eventSectorId);
                continue;
            }
            Integer quantity = eventSectorQuantities.get(eventSectorId);
            redisTemplate.opsForValue().increment(availableTicketsKey, quantity);
            log.info("Returned {} standing tickets to sector {}",
                    quantity, eventSectorId);
        }
    }
}
