package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.AddAllSeatsToEvent;
import org.ticketf_backend.request.AddSeatsBySeatNumbersToEvent;
import org.ticketf_backend.request.AddSeatsBySectorAndRowNumberToEvent;
import org.ticketf_backend.request.AddSeatsBySectorToEvent;
import org.ticketf_backend.status.EventStatus;

import java.math.BigDecimal;
import java.util.*;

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
            String finalStatus = (isLockedInRedis && "FREE".equals(eventSeat.getStatus()))
                    ? "RESERVED"
                    : eventSeat.getStatus();
            result.add(mapEventSeatToDTO(eventSeat, finalStatus));
        }
        return result;
    }

    @Transactional
    public List<EventSeatDTO> addAllSeats(AddAllSeatsToEvent addSeatsRequest, UUID loggedUserId) {
        Event event = getValidEvent(addSeatsRequest.getEventId(), loggedUserId);
        return addSeatsToEvent(event, event.getLocation().getSeats(), addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> deleteAllSeats(Long eventId,UUID loggedUserId) {
        Event event = getValidEvent(eventId, loggedUserId);
        List<EventSeat> eventSeatsToDelete = eventSeatRepository.findALlByEvent_EventIdAndStatus(eventId, "FREE");
        List<Long> eventSeatIdsToDelete = eventSeatsToDelete.stream().map(EventSeat::getId).toList();
        eventSeatRepository.markAsUnavailableByIdIn(eventSeatIdsToDelete);
        event.removeEventSeats(eventSeatsToDelete);
        return event.getEventSeats().stream().map(es -> mapEventSeatToDTO(es, "FREE")).toList();
    }

    @Transactional
    public List<EventSeatDTO> addSeatsBySector(AddSeatsBySectorToEvent addSeatsRequest, UUID loggedUserId) {
        Event event = getValidEvent(addSeatsRequest.getEventId(), loggedUserId);
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSector(
                event.getLocation().getLocationId(), addSeatsRequest.getSector()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> deleteSeatsBySector(Long eventId,String sector,UUID loggedUserId) {
        Event event = getValidEvent(eventId, loggedUserId);
        List<EventSeat> eventSeatsToDelete = eventSeatRepository.findALlByEvent_EventIdAndSeat_SectorAndStatus(eventId,sector,"FREE");
        List<Long> eventSeatIdsToDelete = eventSeatsToDelete.stream().map(EventSeat::getId).toList();
        eventSeatRepository.markAsUnavailableByIdIn(eventSeatIdsToDelete);
        event.removeEventSeats(eventSeatsToDelete);
        return event.getEventSeats().stream().map(es -> mapEventSeatToDTO(es, "FREE")).toList();
    }

    @Transactional
    public List<EventSeatDTO> addSeatsByRowNumber(AddSeatsBySectorAndRowNumberToEvent addSeatsRequest, UUID loggedUserId) {
        Event event = getValidEvent(addSeatsRequest.getEventId(), loggedUserId);
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSectorAndRowNumber(
                event.getLocation().getLocationId(), addSeatsRequest.getSector(), addSeatsRequest.getRowNumber()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> deleteSeatsByRowNumbers(Long eventId,String sector,Integer rowNumber,UUID loggedUserId) {
        Event event = getValidEvent(eventId, loggedUserId);
        List<EventSeat> eventSeatsToDelete = eventSeatRepository.findALlByEvent_EventIdAndSeat_SectorAndSeat_RowNumberAndStatus(eventId,sector,rowNumber,"FREE");
        List<Long> eventSeatIdsToDelete = eventSeatsToDelete.stream().map(EventSeat::getId).toList();
        eventSeatRepository.markAsUnavailableByIdIn(eventSeatIdsToDelete);
        event.removeEventSeats(eventSeatsToDelete);
        return event.getEventSeats().stream().map(es -> mapEventSeatToDTO(es, "FREE")).toList();
    }


    @Transactional
    public List<EventSeatDTO> addSeatsBySeatNumber(AddSeatsBySeatNumbersToEvent addSeatsRequest, UUID loggedUserId) {
        Event event = getValidEvent(addSeatsRequest.getEventId(), loggedUserId);
        List<Seat> seats = seatRepository.findByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(
                event.getLocation().getLocationId(), addSeatsRequest.getSector(),
                addSeatsRequest.getRowNumber(), addSeatsRequest.getSeatNumbers()
        );
        return addSeatsToEvent(event, seats, addSeatsRequest.getPrice());
    }

    @Transactional
    public List<EventSeatDTO> deleteSeatsBySeatNumber(Long eventId,String sector,Integer rowNumber,List<Integer> seatNumbers,UUID loggedUserId) {
        Event event = getValidEvent(eventId, loggedUserId);
        List<EventSeat> eventSeatsToDelete = eventSeatRepository.findALlByEvent_EventIdAndSeat_SectorAndSeat_RowNumberAndSeat_SeatNumberInAndStatus(eventId,sector,rowNumber,seatNumbers,"FREE");
        List<Long> eventSeatIdsToDelete = eventSeatsToDelete.stream().map(EventSeat::getId).toList();
        eventSeatRepository.markAsUnavailableByIdIn(eventSeatIdsToDelete);
        event.removeEventSeats(eventSeatsToDelete);
        return event.getEventSeats().stream().map(es -> mapEventSeatToDTO(es, "FREE")).toList();
    }

    private Event getValidEvent(Long eventId, UUID loggedUserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        if(!event.getOrganizer().getUser().getUserId().equals(loggedUserId)){
            throw new AccessDeniedException("You do not have permission to edit this event");
        }
        if(!event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event status must be DRAFT");
        }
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