package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.*;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.*;
import org.ticketf_backend.request.AddEventRequest;
import org.ticketf_backend.request.UpdateEventRequest;
import org.ticketf_backend.status.EventStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {
    static final int RECOMMENDATIONS_SIZE=10;
    private final StringRedisTemplate redisTemplate;
    private final EventRepository eventRepository;
    private final ArtistRepository artistRepository;
    private final OrganizerRepository organizerRepository;
    private final LocationRepository locationRepository;
    private final EventSeatRepository eventSeatRepository;
    private final EventArtistRepository eventArtistRepository;

    public Page<EventDTO> getLatestEvents(Pageable pageable) {
        LocalDateTime currentDate = LocalDateTime.now();
        return eventRepository.findAllByEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(EventStatus.PUBLISHED,currentDate, pageable).map(this::mapEventToDTO);
    }

    public List<EventDTO> getTrendingEvents() {
        List<Long> trendingEventsIds =  redisTemplate.opsForZSet().reverseRange("ranking:events",0,RECOMMENDATIONS_SIZE-1).stream().map(Long::parseLong).toList();
        List<Event> events = eventRepository.findAllByEventIdIn(trendingEventsIds);
        return trendingEventsIds.stream()
                .map(id -> events.stream()
                        .filter(e -> e.getEventId().equals(id))
                        .findFirst()
                        .orElse(null)
                )
                .filter(Objects::nonNull)
                .map(this::mapEventToDTO)
                .toList();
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
        Event event = getEventEntity(updateEventRequest.getEventId(), loggedUserId);
        if(!event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event status must be DRAFT");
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
        Event event = getEventEntity(eventId, loggedUserId);
        eventRepository.delete(event);
    }

    @Transactional
    public EventDTO addArtistToEvent(Long eventId, Long artistId, UUID loggedUserId) {
        Event event = getEventEntity(eventId, loggedUserId);
        if (eventArtistRepository.existsByEvent_EventIdAndArtist_ArtistId(eventId, artistId)){
            throw new IllegalArgumentException("Artist is already added to event");
        }
        if(!event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event status must be DRAFT");
        }
        Artist artist = artistRepository.findById(artistId).orElseThrow(() -> new NoSuchElementException("Artist with this ID does not exist"));
        EventArtist entry = new EventArtist(event,artist);
        EventArtist savedArtist = eventArtistRepository.save(entry);
        event.addEventArtist(savedArtist);
        return mapEventToDTO(event);
    }

    @Transactional
    public EventDTO deleteArtistFromEvent(Long eventId, Long artistId,UUID loggedUserId) {
        Event event = getEventEntity(eventId, loggedUserId);
        EventArtist eventArtist = eventArtistRepository.findByEvent_EventIdAndArtist_ArtistId(eventId, artistId).orElseThrow(() -> new NoSuchElementException("Artist is not added to this event"));
        if(!event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event status must be DRAFT");
        }
        event.removeEventArtist(eventArtist);
        eventArtistRepository.delete(eventArtist);
        return mapEventToDTO(event);
    }

    @Transactional
    public void draftEvent(Long eventId, UUID loggedUserId) {
        Event event = getEventEntity(eventId, loggedUserId);
        if(event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event is already in draft");
        }
        if(!event.getEventStatus().equals(EventStatus.PUBLISHED)){
            throw new IllegalStateException("Event status must be PUBLISHED");
        }
        event.setEventStatus(EventStatus.DRAFT);
    }

    @Transactional
    public void publishEvent(Long eventId, UUID loggedUserId) {
        Event event = getEventEntity(eventId, loggedUserId);
        if(event.getEventStatus().equals(EventStatus.PUBLISHED)){
            throw new IllegalStateException("Event is already published");
        }
        if(!event.getEventStatus().equals(EventStatus.DRAFT)){
            throw new IllegalStateException("Event status must be DRAFT");
        }
        if(eventSeatRepository.countSeatsByEventId(eventId) == 0 || eventArtistRepository.countAllByEvent_EventId(eventId) == 0){
            throw new IllegalStateException("Seats or Artists are not added to event");
        }
        event.setEventStatus(EventStatus.PUBLISHED);
    }

    private Event getEventEntity(Long eventId, UUID loggedUserId) {
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
        if (!event.getOrganizer().getUser().getUserId().equals(loggedUserId)) {
            throw new AccessDeniedException("You don't have permission to update this event");
        }
        return event;
    }

    private EventDTO mapEventToDTO(Event event){
        return new EventDTO(
                event.getEventId(),
                event.getName(),
                event.getStartDate(),
                event.getEndDate(),
                event.getImgId(),
                event.getImgUrl(),
                mapLocationToSummaryDTO(event.getLocation()),
                mapOrganizerToSummaryDTO(event.getOrganizer()),
                event.getEventStatus(),event.getDescription(),
                event.getEventArtists().stream().map(this::mapArtistToSummaryDTO).toList()
        );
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

    private ArtistSummaryDTO mapArtistToSummaryDTO(EventArtist eventArtist){
        Artist artist = eventArtist.getArtist();
        return new ArtistSummaryDTO(
                artist.getArtistId(),
                artist.getFirstName(),
                artist.getLastName(),
                artist.getBirthDate(),
                artist.getBirthplace(),
                artist.getDescription(),
                artist.getImgId(),
                artist.getImgUrl()
        );
    }
}
