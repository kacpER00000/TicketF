package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.EventDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.*;
import org.ticketf_backend.request.AddEventRequest;
import org.ticketf_backend.request.UpdateEventRequest;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.SectorType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private ArtistRepository artistRepository;

    @Mock
    private OrganizerRepository organizerRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventArtistRepository eventArtistRepository;

    @Mock
    private EventSectorRepository eventSectorRepository;

    @InjectMocks
    private EventService eventService;

    private Event createMockEvent(Long eventId, UUID organizerUserId) {
        City city = new City("00-001", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);

        Location location = new Location(city, "Main St", "Arena", "http://locImg", "locImg1");
        location.setLocationId(10L);

        User user = new User("org@example.com", "pass", "Org", "Owner");
        user.setUserId(organizerUserId);

        Organizer organizer = new Organizer("ShortOrg", "Full Organizer Name", "http://orgImg", "orgImg1");
        organizer.setOrganizerId(20L);
        organizer.setUser(user);

        Event event = new Event(
                "Test Event",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2),
                location,
                organizer,
                "Description",
                "http://eventImg",
                "eventImg1"
        );
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.DRAFT);
        ReflectionTestUtils.setField(event, "eventArtists", new ArrayList<>());
        ReflectionTestUtils.setField(event, "eventSectors", new ArrayList<>());

        return event;
    }

    @Test
    public void shouldGetLatestEvents() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findAllByEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(eq(EventStatus.PUBLISHED), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(eventPage);

        Page<EventDTO> result = eventService.getLatestEvents(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Test Event", result.getContent().get(0).getName());
    }

    @Test
    public void shouldGetLatestEventsByLocation() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByLocation_LocationIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(eq(10L), eq(EventStatus.PUBLISHED), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(eventPage);

        Page<EventDTO> result = eventService.getLatestEventsByLocation(10L, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Test Event", result.getContent().get(0).getName());
    }

    @Test
    public void shouldGetLatestEventsByOrganizer() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByOrganizer_OrganizerIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(eq(20L), eq(EventStatus.PUBLISHED), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(eventPage);

        Page<EventDTO> result = eventService.getLatestEventsByOrganizer(20L, pageable);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    public void shouldGetAllEventsByOrganizer() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByOrganizer_OrganizerIdAndStartDateGreaterThanEqualOrderByStartDateAsc(eq(20L), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(eventPage);

        Page<EventDTO> result = eventService.getAllEventsByOrganizer(20L, pageable);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    public void shouldGetEventByIdSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        EventDTO dto = eventService.getEventById(1L);

        assertNotNull(dto);
        assertEquals(1L, dto.getEventId());
        assertEquals("Test Event", dto.getName());
    }

    @Test
    public void shouldThrowExceptionWhenEventNotFoundById() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> eventService.getEventById(99L));
    }

    @Test
    public void shouldAddEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event mockEvent = createMockEvent(1L, userId);

        AddEventRequest request = new AddEventRequest();
        request.setName("New Event");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setEndDate(LocalDateTime.now().plusDays(2));
        request.setLocationId(10L);
        request.setOrganizerId(20L);
        request.setDescription("New Description");
        request.setImgUrl("http://img");
        request.setImgId("img1");

        when(eventRepository.existsByName("New Event")).thenReturn(false);
        when(organizerRepository.findById(20L)).thenReturn(Optional.of(mockEvent.getOrganizer()));
        when(locationRepository.findById(10L)).thenReturn(Optional.of(mockEvent.getLocation()));
        when(eventRepository.save(any(Event.class))).thenReturn(mockEvent);

        EventDTO result = eventService.addEvent(request);

        assertNotNull(result);
        assertEquals("Test Event", result.getName());
        verify(eventRepository, times(1)).save(any(Event.class));
    }

    @Test
    public void shouldThrowExceptionWhenAddingDuplicateEventName() {
        AddEventRequest request = new AddEventRequest();
        request.setName("Duplicate Event");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setEndDate(LocalDateTime.now().plusDays(2));
        request.setLocationId(10L);
        request.setOrganizerId(20L);
        request.setDescription("Desc");

        when(eventRepository.existsByName("Duplicate Event")).thenReturn(true);

        assertThrows(NoSuchElementException.class, () -> eventService.addEvent(request));
        verify(eventRepository, never()).save(any());
    }

    @Test
    public void shouldUpdateEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        UpdateEventRequest request = new UpdateEventRequest();
        request.setEventId(1L);
        request.setName("Updated Name");
        request.setStartDate(LocalDateTime.now().plusDays(2));
        request.setEndDate(LocalDateTime.now().plusDays(3));
        request.setLocationId(10L);
        request.setOrganizerId(20L);
        request.setDescription("Updated Description");
        request.setImageChanged(true);
        request.setImgUrl("http://newImg");
        request.setImgId("newImg1");

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        EventDTO updated = eventService.updateEvent(request, userId);

        assertNotNull(updated);
        assertEquals("Updated Name", updated.getName());
        assertEquals("Updated Description", updated.getDescription());
    }

    @Test
    public void shouldThrowAccessDeniedExceptionWhenUpdatingEventByOtherUser() {
        UUID ownerUserId = UUID.randomUUID();
        UUID attackerUserId = UUID.randomUUID();
        Event event = createMockEvent(1L, ownerUserId);

        UpdateEventRequest request = new UpdateEventRequest();
        request.setEventId(1L);
        request.setName("Updated Name");

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(AccessDeniedException.class, () -> eventService.updateEvent(request, attackerUserId));
    }

    @Test
    public void shouldThrowIllegalStateExceptionWhenUpdatingNonDraftEvent() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        UpdateEventRequest request = new UpdateEventRequest();
        request.setEventId(1L);
        request.setName("Updated Name");

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () -> eventService.updateEvent(request, userId));
    }

    @Test
    public void shouldThrowIllegalArgumentExceptionWhenStartDateAfterEndDate() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        UpdateEventRequest request = new UpdateEventRequest();
        request.setEventId(1L);
        request.setStartDate(LocalDateTime.now().plusDays(5));
        request.setEndDate(LocalDateTime.now().plusDays(2));

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () -> eventService.updateEvent(request, userId));
    }

    @Test
    public void shouldCancelEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertDoesNotThrow(() -> eventService.cancelEvent(1L, userId));
        verify(eventRepository, times(1)).delete(event);
    }

    @Test
    public void shouldAddArtistToEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        Long artistId = 50L;
        Artist artist = new Artist("John", "Doe", LocalDate.of(1990, 1, 1), "Warsaw", "Desc");
        artist.setArtistId(artistId);

        EventArtist savedEntry = new EventArtist(event, artist);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventArtistRepository.existsByEvent_EventIdAndArtist_ArtistId(1L, artistId)).thenReturn(false);
        when(artistRepository.findById(artistId)).thenReturn(Optional.of(artist));
        when(eventArtistRepository.save(any(EventArtist.class))).thenReturn(savedEntry);

        EventDTO result = eventService.addArtistToEvent(1L, artistId, userId);

        assertNotNull(result);
        assertEquals(1, result.getArtists().size());
        assertEquals("John", result.getArtists().get(0).getFirstName());
    }

    @Test
    public void shouldThrowExceptionWhenAddingAlreadyAddedArtistToEvent() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        Long artistId = 50L;

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventArtistRepository.existsByEvent_EventIdAndArtist_ArtistId(1L, artistId)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> eventService.addArtistToEvent(1L, artistId, userId));
    }

    @Test
    public void shouldDeleteArtistFromEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        Long artistId = 50L;
        Artist artist = new Artist("John", "Doe", LocalDate.of(1990, 1, 1), "Warsaw", "Desc");
        artist.setArtistId(artistId);
        EventArtist eventArtist = new EventArtist(event, artist);
        event.addEventArtist(eventArtist);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventArtistRepository.findByEvent_EventIdAndArtist_ArtistId(1L, artistId)).thenReturn(Optional.of(eventArtist));

        EventDTO result = eventService.deleteArtistFromEvent(1L, artistId, userId);

        assertNotNull(result);
        assertEquals(0, result.getArtists().size());
        verify(eventArtistRepository, times(1)).delete(eventArtist);
    }

    @Test
    public void shouldDraftEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertDoesNotThrow(() -> eventService.draftEvent(1L, userId));
        assertEquals(EventStatus.DRAFT, event.getEventStatus());
    }

    @Test
    public void shouldThrowIllegalStateExceptionWhenDraftingAlreadyDraftEvent() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () -> eventService.draftEvent(1L, userId));
    }

    @Test
    public void shouldPublishEventSuccessfully() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventArtistRepository.countAllByEvent_EventId(1L)).thenReturn(2L);
        when(eventSectorRepository.countAllByEvent_EventIdAndSectorType(1L, SectorType.STANDING)).thenReturn(1L);

        assertDoesNotThrow(() -> eventService.publishEvent(1L, userId));
        assertEquals(EventStatus.PUBLISHED, event.getEventStatus());
    }

    @Test
    public void shouldThrowIllegalStateExceptionWhenPublishingWithoutSeatsOrArtists() {
        UUID userId = UUID.randomUUID();
        Event event = createMockEvent(1L, userId);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(eventArtistRepository.countAllByEvent_EventId(1L)).thenReturn(0L);

        assertThrows(IllegalStateException.class, () -> eventService.publishEvent(1L, userId));
    }
}
