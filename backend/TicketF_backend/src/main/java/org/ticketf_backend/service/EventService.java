package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cglib.core.Local;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.EventDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.OrganizerSummaryDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.model.Organizer;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.repository.OrganizerRepository;
import org.ticketf_backend.request.AddEventRequest;
import org.ticketf_backend.request.UpdateEventRequest;
import org.ticketf_backend.status.EventStatus;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final OrganizerRepository organizerRepository;
    private final LocationRepository locationRepository;

    public Page<EventDTO> getLatestEvents(Pageable pageable) {
        LocalDateTime currentDate = LocalDateTime.now();
        return eventRepository.findAllByEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(EventStatus.PUBLISHED,currentDate, pageable).map(this::mapEventToDTO);
    }

    public Page<EventDTO> getLatestEventsByLocation(Long locationId, Pageable pageable) {
        LocalDateTime currentDate = LocalDateTime.now();
        return eventRepository.findByLocation_LocationIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(locationId, EventStatus.PUBLISHED,currentDate, pageable).map(this::mapEventToDTO);
    }

    public Page<EventDTO> getLatestEventsByOrganizer(Long organizerId, Pageable pageable) {
        LocalDateTime currentDate = LocalDateTime.now();
        return eventRepository.findByOrganizer_OrganizerIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(organizerId, EventStatus.PUBLISHED, currentDate, pageable).map(this::mapEventToDTO);
    }

    public Page<EventDTO> getAllEventsByOrganizer(Long organizerId, Pageable pageable) {
        LocalDateTime currentDate = LocalDateTime.now();
        return eventRepository.findByOrganizer_OrganizerIdAndStartDateGreaterThanEqualOrderByStartDateAsc(organizerId,currentDate, pageable).map(this::mapEventToDTO);
    }

    public EventDTO getEventById(Long eventId) {
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        return mapEventToDTO(event);
    }

    @Transactional
    public EventDTO addEvent(AddEventRequest addEventRequest) {
        if(eventRepository.existsByName(addEventRequest.getName())) {
            throw new NoSuchElementException("Event with name " + addEventRequest.getName() + " already exists");
        }
        Organizer organizer = organizerRepository.findById(addEventRequest.getOrganizerId()).orElseThrow(() -> new NoSuchElementException("Organizer with this ID does not exist"));
        Location location = locationRepository.findById(addEventRequest.getLocationId()).orElseThrow(() -> new NoSuchElementException("Location with this ID does not exist"));
        Event event = new Event(addEventRequest.getName(), addEventRequest.getStartDate(), addEventRequest.getEndDate(), location, organizer, addEventRequest.getDescription(), addEventRequest.getImgUrl(), addEventRequest.getImgId());
        Event savedEvent = eventRepository.save(event);
        return mapEventToDTO(savedEvent);
    }

    @Transactional
    public EventDTO updateEvent(UpdateEventRequest updateEventRequest, UUID loggedUserId) {
        Event event = eventRepository.findById(updateEventRequest.getEventId()).orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        if (!event.getOrganizer().getUser().getUserId().equals(loggedUserId)) {
            throw new AccessDeniedException("You don't have permission to update this event");
        }
        if(updateEventRequest.getName() != null) {
            event.setName(updateEventRequest.getName());
        }
        LocalDateTime newStart = updateEventRequest.getStartDate() != null ? updateEventRequest.getStartDate() : event.getStartDate();
        LocalDateTime newEnd = updateEventRequest.getEndDate() != null ? updateEventRequest.getEndDate() : event.getEndDate();
        if (!newStart.isBefore(newEnd)) {
            throw new IllegalArgumentException("Start date must be before the end date.");
        }
        event.setStartDate(newStart);
        event.setEndDate(newEnd);
        if(updateEventRequest.getLocationId() != null && !event.getLocation().getLocationId().equals(updateEventRequest.getLocationId())) {
            Location oldLocation = event.getLocation();
            oldLocation.removeEvent(event);
            Location newLocation = locationRepository.findById(updateEventRequest.getLocationId()).orElseThrow(() -> new NoSuchElementException("Location with this ID does not exist"));
            event.setLocation(newLocation);
        }
        if(updateEventRequest.getOrganizerId() != null && !event.getOrganizer().getOrganizerId().equals(updateEventRequest.getOrganizerId())) {
            Organizer oldOrganizer = event.getOrganizer();
            oldOrganizer.removeEvent(event);
            Organizer newOrganizer = organizerRepository.findById(updateEventRequest.getOrganizerId()).orElseThrow(() -> new NoSuchElementException("Organizer with this ID does not exist"));
            event.setOrganizer(newOrganizer);
        }
        if(updateEventRequest.getDescription() != null) {
            event.setDescription(updateEventRequest.getDescription());
        }
        if(updateEventRequest.isImageChanged()) {
            event.setImgUrl(updateEventRequest.getImgUrl());
            event.setImgId(updateEventRequest.getImgId());
        }
        return mapEventToDTO(event);
    }

    @Transactional
    public void cancelEvent(Long eventId, UUID loggedUserId) {
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        if (!event.getOrganizer().getUser().getUserId().equals(loggedUserId)) {
            throw new AccessDeniedException("You don't have permission to update this event");
        }
        eventRepository.delete(event);
    }

    private EventDTO mapEventToDTO(Event event){
        return new EventDTO(event.getEventId(),event.getName(),event.getStartDate(),event.getEndDate(),event.getImgId(),event.getImgUrl(),mapLocationToSummaryDTO(event.getLocation()),mapOrganizerToSummaryDTO(event.getOrganizer()),event.getEventStatus(),event.getDescription());
    }

    private LocationSummaryDTO mapLocationToSummaryDTO(Location location){
        City city = location.getCity();
        return new LocationSummaryDTO(location.getLocationId(), location.getName(), location.getStreet(), new CityDTO(
                city.getCityId(), city.getCityCode(), city.getCityName()
        ), location.getImgId(), location.getImgUrl());
    }

    private OrganizerSummaryDTO mapOrganizerToSummaryDTO(Organizer organizer){
        return new OrganizerSummaryDTO(organizer.getOrganizerId(), organizer.getShortName(), organizer.getFullName(), organizer.getImgId(), organizer.getImgUrl());
    }
}
