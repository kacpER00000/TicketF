package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.repository.EventSeatRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class EventSeatService {
    private final EventSeatRepository eventSeatRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public List<EventSeatDTO> getSeatsByEventId(Long eventId){
        List<EventSeat> eventSeats = eventSeatRepository.getEventSeatsByEvent_id(eventId);
        for(EventSeat eventSeat : eventSeats){
            String lockKey = "lock:event:" + eventId + ":seat:" + eventSeat.getSeat().getSeatId();
            if(redisTemplate.hasKey(lockKey)){
                eventSeat.setStatus("RESERVED");
            }
        }
        return eventSeats.stream().map(this::mapToDTO).toList();
    }

    @Transactional
    public void updateStatus(Long eventSeatId,String status){
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId).orElseThrow(() -> new NoSuchElementException("Event Seat not found"));
        eventSeat.setStatus(status);
    }

    private EventSeatDTO mapToDTO(EventSeat eventSeat){
        return new EventSeatDTO(eventSeat.getId(), eventSeat.getEvent().getEventId(), eventSeat.getSeat().getSeatId(), eventSeat.getStatus(), eventSeat.getPrice());
    }
}
