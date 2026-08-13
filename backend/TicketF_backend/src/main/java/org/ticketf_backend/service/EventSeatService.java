package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.repository.EventSeatRepository;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventSeatService {
    private final EventSeatRepository eventSeatRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public List<EventSeatDTO> getSeatsByEventId(Long eventId) {
        List<EventSeat> eventSeats = eventSeatRepository.findByEvent_EventId(eventId);
        List<String> lockKeys = eventSeats.stream()
                .map(es -> "lock:event:" + eventId + ":seat:" + es.getSeat().getSeatId())
                .toList();
        List<Object> locks = redisTemplate.opsForValue().multiGet(lockKeys);

        List<EventSeatDTO> result = new ArrayList<>();

        for (int i = 0; i < eventSeats.size(); i++) {
            EventSeat eventSeat = eventSeats.get(i);
            boolean isLockedInRedis = locks != null && locks.get(i) != null;
            String finalStatus = (isLockedInRedis && "AVAILABLE".equals(eventSeat.getStatus()))
                    ? "RESERVED"
                    : eventSeat.getStatus();
            result.add(mapEventSeatToDTO(eventSeat, finalStatus));
        }
        return result;
    }

    private EventSeatDTO mapEventSeatToDTO(EventSeat eventSeat, String dynamicStatus) {
        Seat seat = eventSeat.getSeat();
        return new EventSeatDTO(
                eventSeat.getId(),
                dynamicStatus,
                eventSeat.getPrice(),
                seat.getSector(),
                seat.getRowNumber(),
                seat.getSeatNumber()
        );
    }
}