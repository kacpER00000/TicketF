package org.ticketf_backend.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisKeyExpiredEvent;
import org.springframework.stereotype.Component;
import org.ticketf_backend.event.SeatUnlockedEvent;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisExpirationListener {

    private final ApplicationEventPublisher publisher;

    @EventListener
    public void handleRedisKeyExpiredEvent(RedisKeyExpiredEvent event) {

        String expiredKey = new String((byte[]) event.getId(), StandardCharsets.UTF_8);
        log.info("Redis key expired: {}", expiredKey);
        if (expiredKey.startsWith("event:")) {
            String[] parts = expiredKey.split(":");
            Long eventId = Long.parseLong(parts[1]);
            Long seatId = Long.parseLong(parts[3]);
            log.info("Publishing SeatUnlockedEvent for eventId: {}, seatId: {}", eventId, seatId);
            publisher.publishEvent(
                    new SeatUnlockedEvent(eventId, seatId)
            );
        }
    }
}