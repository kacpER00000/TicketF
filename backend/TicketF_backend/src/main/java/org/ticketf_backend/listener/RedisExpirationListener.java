package org.ticketf_backend.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisKeyExpiredEvent;
import org.springframework.stereotype.Component;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.service.OrderService;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisExpirationListener {
    private final OrderService orderService;
    private final ApplicationEventPublisher publisher;

    private String getKey(byte[] key){
        return new String(key, StandardCharsets.UTF_8);
    }

    @EventListener
    public void handleSeatExpiration(RedisKeyExpiredEvent<String> event) {
        String keyspace = event.getKeyspace();
        String id = getKey(event.getId());
        log.info("Redis key expired - keyspace: {}, id: {}", keyspace, id);
        if ("lock".equals(keyspace)) {
            String[] parts = id.split(":");
            Long eventId = Long.parseLong(parts[1]);
            Long eventSeatId = Long.parseLong(parts[3]);
            log.info("Publishing SeatUnlockedEvent for eventId: {}, eventSeatId: {}", eventId, eventSeatId);
            publisher.publishEvent(
                    new SeatUnlockedEvent(eventId, eventSeatId)
            );
        }
    }

    @EventListener
    public void handleOrderCheck(RedisKeyExpiredEvent<String> event){
        String keyspace = event.getKeyspace();
        String id = getKey(event.getId());
        log.info("Redis key expired - keyspace: {}, id: {}", keyspace, id);
        if ("order".equals(keyspace)) {
            UUID orderId = UUID.fromString(id);
            log.info("Handling order expiration check for orderId: {}", orderId);
            orderService.expireOrder(orderId);
        }
    }
}