package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.dto.EventSectorDTO;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.*;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.SectorType;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventSectorService {
    private final EventSeatRepository eventSeatRepository;
    private final EventSectorRepository eventSectorRepository;
    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional(readOnly = true)
    public List<EventSectorDTO> getSeatsByEventId(Long eventId) {
        List<EventSector> eventSectors = eventSectorRepository.findAllByEventIdWithSeats(eventId);

        List<EventSectorDTO> results = new ArrayList<>();

        for (EventSector eventSector : eventSectors) {
            List<EventSeat> eventSeats = eventSector.getEventSeats();
            List<EventSeatDTO> seats = new ArrayList<>();

            if (eventSeats != null && !eventSeats.isEmpty()) {
                List<String> lockKeys = eventSeats.stream()
                        .map(es -> "lock:event:" + eventId + ":seat:" + es.getId())
                        .toList();

                List<Object> locks = redisTemplate.opsForValue().multiGet(lockKeys);

                for (int i = 0; i < eventSeats.size(); i++) {
                    EventSeat eventSeat = eventSeats.get(i);
                    boolean isLockedInRedis = locks != null && locks.get(i) != null;
                    EventSeatStatus finalStatus = (isLockedInRedis && eventSeat.getStatus() == EventSeatStatus.FREE)
                            ? EventSeatStatus.RESERVED
                            : eventSeat.getStatus();
                    seats.add(DTOMapper.toEventSeatDTO(eventSeat, finalStatus));
                }
            }

            results.add(DTOMapper.toEventSectorDTO(eventSector, seats));
        }
        return results;
    }

    @Transactional
    public List<EventSectorDTO> addConfigurationToEvent(UUID loggedUserId,Long eventId, List<SectorConfigurationRequest> sectorConfigurationsRequest){
        if (sectorConfigurationsRequest == null || sectorConfigurationsRequest.isEmpty()) {
            throw new IllegalArgumentException("Sector configurations cannot be empty");
        }
        Event event = getValidEvent(eventId,loggedUserId);
        Location location = event.getLocation();

        Set<Long> alreadyConfiguredSectorIds = new HashSet<>();
        if (event.getEventSectors() != null) {
            event.getEventSectors().forEach(es -> alreadyConfiguredSectorIds.add(es.getSector().getSectorId()));
        }

        List<EventSector> newEventSectors = new ArrayList<>();

        for(SectorConfigurationRequest request : sectorConfigurationsRequest) {
            if (request.getSectorId() == null || request.getSectorType() == null || request.getPrice() == null) {
                throw new IllegalArgumentException("Sector ID, event type and price are required");
            }
            if (!alreadyConfiguredSectorIds.add(request.getSectorId())) {
                throw new IllegalArgumentException("Sector ID " + request.getSectorId() + " is already configured for this event");
            }
            Sector sector = location.getSectors().stream()
                    .filter(s -> s.getSectorId().equals(request.getSectorId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Sector ID " + request.getSectorId() + " invalid or does not belong to location"));

            EventSector eventSector;
            if (request.getSectorType() == SectorType.SEATED) {
                List<Long> seatsIds = request.getSeatsIds();
                if (seatsIds == null || seatsIds.isEmpty()) {
                    throw new IllegalArgumentException("Seat IDs are required for a SEATED sector");
                }
                if (new HashSet<>(seatsIds).size() != seatsIds.size()) {
                    throw new IllegalArgumentException("Seat IDs must not contain duplicates");
                }
                List<Seat> seats = seatRepository.findAllById(seatsIds);

                if (seats.size() != seatsIds.size()) {
                    throw new IllegalArgumentException("Some seats were not found in database");
                }
                if (seats.stream().anyMatch(s -> !s.getSector().getSectorId().equals(sector.getSectorId()))) {
                    throw new IllegalArgumentException("Some seats do not belong to this sector");
                }
                eventSector = new EventSector(event, sector, request.getPrice(), SectorType.SEATED, seats.size());
                List<EventSeat> newEventSeats = seats.stream()
                        .map(seat -> new EventSeat(eventSector, seat))
                        .collect(Collectors.toCollection(ArrayList::new));

                eventSector.setEventSeats(newEventSeats);
                eventSector.setAvailableTickets(newEventSeats.size());
            } else {
                if (request.getTotalCapacity() == null || request.getTotalCapacity() <= 0) {
                    throw new IllegalArgumentException("Total capacity must be greater than zero for a STANDING sector");
                }
                eventSector = new EventSector(event, sector, request.getPrice(), request.getSectorType(), request.getTotalCapacity());
                eventSector.setAvailableTickets(request.getTotalCapacity());
            }
            newEventSectors.add(eventSector);
        }
        List<EventSector> savedSectors = eventSectorRepository.saveAll(newEventSectors);
        List<EventSector> savedSectorsStanding = savedSectors.stream().filter(es -> es.getSectorType().equals(SectorType.STANDING)).toList();
        for(EventSector savedSector : savedSectorsStanding) {
            String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + savedSector.getEventSectorId() + ":availableTickets";
            redisTemplate.opsForValue().set(availableTicketsKey, savedSector.getAvailableTickets());
        }
        return savedSectors.stream().map(DTOMapper::toEventSectorDTO).toList();
    }

    @Transactional
    public List<EventSectorDTO> updateSectorConfigurations(UUID loggedUserId,Long eventId,List<SectorUpdateRequest> updateRequests) {
        if (updateRequests == null || updateRequests.isEmpty()) {
            throw new IllegalArgumentException("Update requests cannot be empty");
        }
        Event event = getValidEvent(eventId,loggedUserId);
        List<EventSector> eventSectors = event.getEventSectors() != null ? event.getEventSectors() : List.of();
        for (SectorUpdateRequest request : updateRequests) {
            EventSector sectorToUpdate = eventSectors.stream()
                    .filter(s -> s.getEventSectorId().equals(request.getEventSectorId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Sector ID " + request.getEventSectorId() + " not found in this event"));

            if (request.getNewPrice() != null) {
                if (request.getNewPrice().signum() <= 0) {
                    throw new IllegalArgumentException("Price must be greater than zero");
                }
                sectorToUpdate.setPrice(request.getNewPrice());
            }

            if (request.getNewTotalCapacity() != null) {
                if (sectorToUpdate.getSectorType().equals(SectorType.SEATED)) {
                    throw new IllegalArgumentException("Cannot directly change capacity of a SEATED sector. You must add/remove physical seats.");
                }
                if (request.getNewTotalCapacity() <= 0) {
                    throw new IllegalArgumentException("Total capacity must be greater than zero");
                }

                int capacityDifference = request.getNewTotalCapacity() - sectorToUpdate.getTotalCapacity();
                int newAvailableTickets = sectorToUpdate.getAvailableTickets() + capacityDifference;

                if (newAvailableTickets < 0) {
                    throw new IllegalArgumentException("Cannot reduce capacity below the number of already sold tickets.");
                }

                sectorToUpdate.setTotalCapacity(request.getNewTotalCapacity());
                sectorToUpdate.setAvailableTickets(newAvailableTickets);
            }
        }

        return eventSectors.stream()
                .map(DTOMapper::toEventSectorDTO)
                .toList();
    }

    @Transactional
    public void removeEventSeats(UUID loggedUserId, Long eventId, RemoveEventSeatsRequest removeEventSeatsRequest) {
        if (removeEventSeatsRequest == null || removeEventSeatsRequest.getEventSectorId() == null
                || removeEventSeatsRequest.getSeatIdsToRemove() == null
                || removeEventSeatsRequest.getSeatIdsToRemove().isEmpty()) {
            throw new IllegalArgumentException("Event sector ID and seat IDs to remove are required");
        }
        getValidEvent(eventId, loggedUserId);
        EventSector sector = eventSectorRepository.findById(removeEventSeatsRequest.getEventSectorId())
                .orElseThrow(() -> new IllegalArgumentException("Sector not found"));

        if (sector.getEvent() == null || !eventId.equals(sector.getEvent().getEventId())) {
            throw new IllegalArgumentException("Sector does not belong to this event");
        }
        if (sector.getSectorType() != SectorType.SEATED) {
            throw new IllegalArgumentException("Cannot remove specific seats from a STANDING sector.");
        }

        Set<Long> idsToRemove = new HashSet<>(removeEventSeatsRequest.getSeatIdsToRemove());
        List<EventSeat> seatsToRemove = sector.getEventSeats().stream()
                .filter(seat -> idsToRemove.contains(seat.getId()))
                .toList();

        if (seatsToRemove.size() != idsToRemove.size()) {
            throw new IllegalArgumentException("Some seats were not found in this sector");
        }

        List<String> lockKeys = seatsToRemove.stream()
                .map(es -> "lock:event:" + eventId + ":seat:" + es.getId())
                .toList();
        List<Object> locks = redisTemplate.opsForValue().multiGet(lockKeys);

        for (int i = 0; i < seatsToRemove.size(); i++) {
            EventSeat seat = seatsToRemove.get(i);
            boolean isLockedInRedis = locks != null && locks.get(i) != null;

            if (isLockedInRedis || seat.getStatus() != EventSeatStatus.FREE) {
                throw new IllegalStateException("Cannot delete seats that are already booked, sold, or currently locked in someone's cart.");
            }
        }

        int removedCount = seatsToRemove.size();
        sector.setTotalCapacity(sector.getTotalCapacity() - removedCount);
        sector.setAvailableTickets(sector.getAvailableTickets() - removedCount);

        eventSeatRepository.markAsUnavailableByIdIn(idsToRemove);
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
}