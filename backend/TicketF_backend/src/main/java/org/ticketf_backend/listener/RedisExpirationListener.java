package org.ticketf_backend.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisKeyExpiredEvent;
import org.springframework.stereotype.Component;
import org.ticketf_backend.event.SeatUnlockedEvent;

@Component
@RequiredArgsConstructor
public class RedisExpirationListener {

    private final ApplicationEventPublisher publisher;

    @EventListener
    public void handleRedisKeyExpiredEvent(RedisKeyExpiredEvent<String> event) {
        String expiredKey = new String(event.getId());
        if (expiredKey.startsWith("lock:event:")) {
            String[] parts = expiredKey.split(":");
            Long eventId = Long.parseLong(parts[2]);
            Long seatId = Long.parseLong(parts[4]);
            publisher.publishEvent(new SeatUnlockedEvent(eventId, seatId));
        }
    }
}