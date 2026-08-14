package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.AddAllSeatsToEvent;
import org.ticketf_backend.request.AddSeatsBySeatNumbersToEvent;
import org.ticketf_backend.request.AddSeatsBySectorAndRowNumberToEvent;
import org.ticketf_backend.request.AddSeatsBySectorToEvent;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class EventSeatService {
    private final EventSeatRepository eventSeatRepository;
    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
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

    @Transactional
    public List<EventSeatDTO> addAllSeats(AddAllSeatsToEvent addSeatsRequest) {
        Event event = getValidEvent(addSeatsRequest.getEventId());
        return addSeatsToEvent(event, event.getLocation().getSeats(), addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> addSeatsBySector(AddSeatsBySectorToEvent addSeatsRequest) {
        Event event = getValidEvent(addSeatsRequest.getEventId());
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSector(
                event.getLocation().getLocationId(), addSeatsRequest.getSector()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> addSeatsByRowNumber(AddSeatsBySectorAndRowNumberToEvent addSeatsRequest) {
        Event event = getValidEvent(addSeatsRequest.getEventId());
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSectorAndRowNumber(
                event.getLocation().getLocationId(), addSeatsRequest.getSector(), addSeatsRequest.getRowNumber()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> addSeatsBySeatNumber(AddSeatsBySeatNumbersToEvent addSeatsRequest) {
        Event event = getValidEvent(addSeatsRequest.getEventId());
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(
                event.getLocation().getLocationId(), addSeatsRequest.getSector(),
                addSeatsRequest.getRowNumber(), addSeatsRequest.getSeatNumbers()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    private Event getValidEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        if (event.getLocation() == null) {
            throw new NoSuchElementException("Event has no assigned location");
        }
        return event;
    }

    private List<EventSeatDTO> addSeatsToEvent(Event event, List<Seat> seats, BigDecimal price) {
        if (seats == null || seats.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> seatIdsToAdd = seats.stream().map(Seat::getSeatId).toList();
        List<Long> alreadyAssignedSeatIds = eventSeatRepository.findAssignedSeatIdsForEvent(event.getEventId(), seatIdsToAdd);

        if (!alreadyAssignedSeatIds.isEmpty()) {
            throw new IllegalArgumentException("Seats with IDs " + alreadyAssignedSeatIds + " are already assigned to this event");
        }

        List<EventSeat> eventSeats = seats.stream().map(seat -> {
            EventSeat eventSeat = new EventSeat();
            eventSeat.setSeat(seat);
            eventSeat.setEvent(event);
            eventSeat.setPrice(price);
            return eventSeat;
        }).toList();

        List<EventSeat> newEventSeats = eventSeatRepository.saveAll(eventSeats);
        return newEventSeats.stream().map(eventSeat -> mapEventSeatToDTO(eventSeat, "FREE")).toList();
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