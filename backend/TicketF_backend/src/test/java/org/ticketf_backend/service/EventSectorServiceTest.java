package org.ticketf_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.EventSectorDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.RemoveEventSeatsRequest;
import org.ticketf_backend.request.SectorConfigurationRequest;
import org.ticketf_backend.request.SectorUpdateRequest;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EventSectorServiceTest {

    private static final Long EVENT_ID = 1L;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventSectorRepository eventSectorRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private EventSectorService eventSectorService;

    private UUID userId;
    private Event event;
    private Sector seatedSector;
    private Sector standingSector;

    @BeforeEach
    public void setUp() {
        userId = UUID.randomUUID();
        event = createMockEvent(EVENT_ID, userId);

        seatedSector = createSector(100L, "Seated A");
        standingSector = createSector(200L, "Standing B");
        ReflectionTestUtils.setField(event.getLocation(), "sectors", new ArrayList<>(List.of(seatedSector, standingSector)));
    }

    // ---------- helpers ----------

    private Event createMockEvent(Long eventId, UUID ownerUserId) {
        City city = new City("00-001", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);

        Location location = new Location(city, "Main St", "Arena", "http://locImg", "locImg1");
        location.setLocationId(10L);

        User user = new User("org@example.com", "pass", "Org", "Owner");
        user.setUserId(ownerUserId);

        Organizer organizer = new Organizer("Org", "Full Org", "http://orgImg", "orgImg1");
        organizer.setOrganizerId(20L);
        organizer.setUser(user);

        Event createdEvent = new Event(
                "Event 1",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2),
                location,
                organizer,
                "Desc",
                "http://img",
                "img1"
        );
        createdEvent.setEventId(eventId);
        createdEvent.setEventStatus(EventStatus.DRAFT);
        ReflectionTestUtils.setField(createdEvent, "eventSectors", new ArrayList<EventSector>());
        return createdEvent;
    }

    private Sector createSector(Long id, String name) {
        Sector sector = new Sector();
        sector.setSectorId(id);
        sector.setName(name);
        return sector;
    }

    private Seat createSeat(Long id, Sector sector, int row, int number) {
        Seat seat = new Seat();
        seat.setSeatId(id);
        seat.setSector(sector);
        seat.setRowNumber(row);
        seat.setSeatNumber(number);
        return seat;
    }

    private EventSeat createEventSeat(Long id, EventSector eventSector, Seat seat, EventSeatStatus status) {
        EventSeat eventSeat = new EventSeat(eventSector, seat);
        eventSeat.setId(id);
        eventSeat.setStatus(status);
        return eventSeat;
    }

    /** Creates a persisted-looking EventSector and registers it in the event. */
    private EventSector createEventSector(Long id, Sector sector, SectorType type, int total, int available) {
        EventSector eventSector = new EventSector(event, sector, BigDecimal.valueOf(100), type, total);
        eventSector.setEventSectorId(id);
        eventSector.setAvailableTickets(available);
        if (type == SectorType.SEATED) {
            eventSector.setEventSeats(new ArrayList<>());
        }
        event.getEventSectors().add(eventSector);
        return eventSector;
    }

    private SectorConfigurationRequest seatedRequest(Long sectorId, List<Long> seatIds) {
        SectorConfigurationRequest request = new SectorConfigurationRequest();
        request.setSectorId(sectorId);
        request.setSectorType(SectorType.SEATED);
        request.setSeatsIds(seatIds);
        request.setPrice(BigDecimal.valueOf(150));
        return request;
    }

    private SectorConfigurationRequest standingRequest(Long sectorId, Integer capacity) {
        SectorConfigurationRequest request = new SectorConfigurationRequest();
        request.setSectorId(sectorId);
        request.setSectorType(SectorType.STANDING);
        request.setTotalCapacity(capacity);
        request.setPrice(BigDecimal.valueOf(80));
        return request;
    }

    private SectorUpdateRequest updateRequest(Long eventSectorId, BigDecimal price, Integer capacity) {
        SectorUpdateRequest request = new SectorUpdateRequest();
        request.setEventSectorId(eventSectorId);
        request.setNewPrice(price);
        request.setNewTotalCapacity(capacity);
        return request;
    }

    private RemoveEventSeatsRequest removeRequest(Long eventSectorId, List<Long> seatIds) {
        RemoveEventSeatsRequest request = new RemoveEventSeatsRequest();
        request.setEventSectorId(eventSectorId);
        request.setSeatIdsToRemove(seatIds);
        return request;
    }

    // ---------- getSeatsByEventId ----------

    @Test
    public void shouldGetSeatsByEventIdWithDynamicRedisStatus() {
        EventSector sector = createEventSector(1L, seatedSector, SectorType.SEATED, 2, 2);
        EventSeat es1 = createEventSeat(100L, sector, createSeat(10L, seatedSector, 1, 1), EventSeatStatus.FREE);
        EventSeat es2 = createEventSeat(101L, sector, createSeat(11L, seatedSector, 1, 2), EventSeatStatus.FREE);
        sector.getEventSeats().addAll(List.of(es1, es2));

        when(eventSectorRepository.findAllByEventIdWithSeats(EVENT_ID)).thenReturn(List.of(sector));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:100", "lock:event:1:seat:101")))
                .thenReturn(Arrays.asList("LOCKED_USER_123", null));

        List<EventSectorDTO> result = eventSectorService.getSeatsByEventId(EVENT_ID);

        assertEquals(1, result.size());
        EventSectorDTO dto = result.get(0);
        assertEquals("Seated A", dto.getSectorName());
        assertEquals(2, dto.getSeats().size());
        assertEquals(EventSeatStatus.RESERVED, dto.getSeats().get(0).getStatus());
        assertEquals(EventSeatStatus.FREE, dto.getSeats().get(1).getStatus());
    }

    @Test
    public void shouldKeepSoldStatusEvenIfSeatIsLockedInRedis() {
        EventSector sector = createEventSector(1L, seatedSector, SectorType.SEATED, 1, 0);
        sector.getEventSeats().add(createEventSeat(100L, sector, createSeat(10L, seatedSector, 1, 1), EventSeatStatus.SOLD));

        when(eventSectorRepository.findAllByEventIdWithSeats(EVENT_ID)).thenReturn(List.of(sector));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:100"))).thenReturn(List.of("LOCKED"));

        List<EventSectorDTO> result = eventSectorService.getSeatsByEventId(EVENT_ID);

        assertEquals(EventSeatStatus.SOLD, result.get(0).getSeats().get(0).getStatus());
    }

    @Test
    public void shouldReturnStandingSectorWithoutSeatsAndWithoutCallingRedis() {
        EventSector standing = createEventSector(2L, standingSector, SectorType.STANDING, 500, 450);

        when(eventSectorRepository.findAllByEventIdWithSeats(EVENT_ID)).thenReturn(List.of(standing));

        List<EventSectorDTO> result = eventSectorService.getSeatsByEventId(EVENT_ID);

        assertEquals(1, result.size());
        assertEquals(SectorType.STANDING, result.get(0).getSectorType());
        assertEquals(500, result.get(0).getTotalCapacity());
        assertEquals(450, result.get(0).getAvailableTickets());
        assertTrue(result.get(0).getSeats().isEmpty());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    public void shouldReturnEmptyListWhenEventHasNoSectors() {
        when(eventSectorRepository.findAllByEventIdWithSeats(EVENT_ID)).thenReturn(Collections.emptyList());

        assertTrue(eventSectorService.getSeatsByEventId(EVENT_ID).isEmpty());
    }

    // ---------- addConfigurationToEvent ----------

    @Test
    public void shouldAddSeatedAndStandingConfiguration() {
        Seat seat1 = createSeat(10L, seatedSector, 1, 1);
        Seat seat2 = createSeat(11L, seatedSector, 1, 2);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(seatRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(seat1, seat2));
        when(eventSectorRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<EventSectorDTO> result = eventSectorService.addConfigurationToEvent(userId, EVENT_ID,
                List.of(seatedRequest(100L, List.of(10L, 11L)), standingRequest(200L, 300)));

        assertEquals(2, result.size());

        ArgumentCaptor<List<EventSector>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventSectorRepository).saveAll(captor.capture());
        EventSector seated = captor.getValue().get(0);
        EventSector standing = captor.getValue().get(1);

        assertEquals(SectorType.SEATED, seated.getSectorType());
        assertEquals(2, seated.getTotalCapacity());
        assertEquals(2, seated.getAvailableTickets());
        assertEquals(2, seated.getEventSeats().size());
        assertTrue(seated.getEventSeats().stream().allMatch(es -> es.getEventSector() == seated));
        assertEquals(2, result.get(0).getSeats().size());
        assertEquals(2, result.get(0).getAvailableTickets());

        assertEquals(SectorType.STANDING, standing.getSectorType());
        assertEquals(300, standing.getTotalCapacity());
        assertEquals(300, standing.getAvailableTickets());
        assertEquals(300, result.get(1).getAvailableTickets());
        assertTrue(result.get(1).getSeats().isEmpty());
    }

    @Test
    public void shouldThrowWhenConfigurationListIsNullOrEmpty() {
        assertThrows(IllegalArgumentException.class, () -> eventSectorService.addConfigurationToEvent(userId, EVENT_ID, null));
        assertThrows(IllegalArgumentException.class, () -> eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of()));
        verifyNoInteractions(eventRepository);
    }

    @Test
    public void shouldThrowWhenSectorDoesNotBelongToLocation() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(999L, 100))));
        verify(eventSectorRepository, never()).saveAll(any());
    }

    @Test
    public void shouldThrowWhenSectorAlreadyConfiguredForEvent() {
        createEventSector(1L, standingSector, SectorType.STANDING, 100, 100);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(200L, 100))));
        verify(eventSectorRepository, never()).saveAll(any());
    }

    @Test
    public void shouldThrowWhenSameSectorAppearsTwiceInRequest() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID,
                        List.of(standingRequest(200L, 100), standingRequest(200L, 50))));
        verify(eventSectorRepository, never()).saveAll(any());
    }

    @Test
    public void shouldThrowWhenRequiredFieldsAreMissing() {
        SectorConfigurationRequest request = standingRequest(200L, 100);
        request.setSectorType(null);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(request)));
    }

    @Test
    public void shouldThrowWhenSeatedSectorHasNoSeatIds() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(seatedRequest(100L, null))));
        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(seatedRequest(100L, List.of()))));
    }

    @Test
    public void shouldThrowWhenSeatIdsContainDuplicates() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(seatedRequest(100L, List.of(10L, 10L)))));
    }

    @Test
    public void shouldThrowWhenSomeSeatsNotFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(seatRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(createSeat(10L, seatedSector, 1, 1)));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(seatedRequest(100L, List.of(10L, 11L)))));
    }

    @Test
    public void shouldThrowWhenSeatsBelongToOtherSector() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(seatRepository.findAllById(List.of(10L))).thenReturn(List.of(createSeat(10L, standingSector, 1, 1)));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(seatedRequest(100L, List.of(10L)))));
    }

    @Test
    public void shouldThrowWhenStandingSectorHasNoValidCapacity() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(200L, null))));
        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(201L, 0))));
    }

    // ---------- getValidEvent rules (exercised through addConfigurationToEvent) ----------

    @Test
    public void shouldThrowNoSuchElementWhenEventDoesNotExist() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(200L, 100))));
    }

    @Test
    public void shouldThrowAccessDeniedExceptionWhenUserNotEventOrganizer() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(AccessDeniedException.class, () ->
                eventSectorService.addConfigurationToEvent(UUID.randomUUID(), EVENT_ID, List.of(standingRequest(200L, 100))));
    }

    @Test
    public void shouldThrowIllegalStateExceptionWhenEventNotDraft() {
        event.setEventStatus(EventStatus.PUBLISHED);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(200L, 100))));
    }

    @Test
    public void shouldThrowNoSuchElementWhenEventHasNoLocation() {
        event.setLocation(null);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(NoSuchElementException.class, () ->
                eventSectorService.addConfigurationToEvent(userId, EVENT_ID, List.of(standingRequest(200L, 100))));
    }

    // ---------- updateSectorConfigurations ----------

    @Test
    public void shouldUpdatePriceAndIncreaseCapacityOfStandingSector() {
        EventSector standing = createEventSector(2L, standingSector, SectorType.STANDING, 100, 60); // 40 sold
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        List<EventSectorDTO> result = eventSectorService.updateSectorConfigurations(userId, EVENT_ID,
                List.of(updateRequest(2L, BigDecimal.valueOf(250), 150)));

        assertEquals(BigDecimal.valueOf(250), standing.getPrice());
        assertEquals(150, standing.getTotalCapacity());
        assertEquals(110, standing.getAvailableTickets());
        assertEquals(1, result.size());
        assertEquals(110, result.get(0).getAvailableTickets());
    }

    @Test
    public void shouldReduceCapacityOfStandingSectorWhenEnoughTicketsRemain() {
        EventSector standing = createEventSector(2L, standingSector, SectorType.STANDING, 100, 60); // 40 sold
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(2L, null, 40)));

        assertEquals(40, standing.getTotalCapacity());
        assertEquals(0, standing.getAvailableTickets());
        assertEquals(BigDecimal.valueOf(100), standing.getPrice());
    }

    @Test
    public void shouldUpdateOnlyPriceOfSeatedSector() {
        EventSector seated = createEventSector(1L, seatedSector, SectorType.SEATED, 10, 10);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(1L, BigDecimal.valueOf(300), null)));

        assertEquals(BigDecimal.valueOf(300), seated.getPrice());
        assertEquals(10, seated.getTotalCapacity());
    }

    @Test
    public void shouldThrowWhenChangingCapacityOfSeatedSector() {
        createEventSector(1L, seatedSector, SectorType.SEATED, 10, 10);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(1L, null, 20))));
    }

    @Test
    public void shouldThrowWhenReducingCapacityBelowSoldTickets() {
        createEventSector(2L, standingSector, SectorType.STANDING, 100, 10); // 90 sold
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(2L, null, 50))));
    }

    @Test
    public void shouldThrowWhenUpdatingUnknownEventSector() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(999L, BigDecimal.TEN, null))));
    }

    @Test
    public void shouldThrowWhenUpdateValuesAreNotPositive() {
        createEventSector(2L, standingSector, SectorType.STANDING, 100, 100);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(2L, BigDecimal.ZERO, null))));
        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of(updateRequest(2L, null, 0))));
    }

    @Test
    public void shouldThrowWhenUpdateRequestsEmpty() {
        assertThrows(IllegalArgumentException.class, () -> eventSectorService.updateSectorConfigurations(userId, EVENT_ID, null));
        assertThrows(IllegalArgumentException.class, () -> eventSectorService.updateSectorConfigurations(userId, EVENT_ID, List.of()));
    }

    @Test
    public void shouldThrowAccessDeniedWhenUpdatingNotOwnedEvent() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(AccessDeniedException.class, () ->
                eventSectorService.updateSectorConfigurations(UUID.randomUUID(), EVENT_ID, List.of(updateRequest(1L, BigDecimal.TEN, null))));
    }

    // ---------- removeEventSeats ----------

    private EventSector seatedSectorWithSeats(Long id, EventSeatStatus secondSeatStatus) {
        EventSector sector = createEventSector(id, seatedSector, SectorType.SEATED, 3, 3);
        sector.getEventSeats().addAll(List.of(
                createEventSeat(1000L, sector, createSeat(10L, seatedSector, 1, 1), EventSeatStatus.FREE),
                createEventSeat(1001L, sector, createSeat(11L, seatedSector, 1, 2), secondSeatStatus),
                createEventSeat(1002L, sector, createSeat(12L, seatedSector, 1, 3), EventSeatStatus.FREE)
        ));
        return sector;
    }

    @Test
    public void shouldRemoveFreeSeatsAndUpdateCounters() {
        EventSector sector = seatedSectorWithSeats(1L, EventSeatStatus.FREE);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(1L)).thenReturn(Optional.of(sector));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:1000", "lock:event:1:seat:1002")))
                .thenReturn(Arrays.asList(null, null));

        eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(1L, List.of(1000L, 1002L)));

        assertEquals(1, sector.getTotalCapacity());
        assertEquals(1, sector.getAvailableTickets());
        assertEquals(1, sector.getEventSeats().size());
        assertEquals(1001L, sector.getEventSeats().get(0).getId());

        ArgumentCaptor<List<EventSeat>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventSeatRepository).deleteAll(captor.capture());
        assertEquals(List.of(1000L, 1002L), captor.getValue().stream().map(EventSeat::getId).toList());
    }

    @Test
    public void shouldNotRemoveSeatsLockedInRedis() {
        EventSector sector = seatedSectorWithSeats(1L, EventSeatStatus.FREE);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(1L)).thenReturn(Optional.of(sector));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:1000")))
                .thenReturn(List.of("LOCKED_BY_USER"));

        assertThrows(IllegalStateException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(1L, List.of(1000L))));

        assertEquals(3, sector.getTotalCapacity());
        assertEquals(3, sector.getEventSeats().size());
        verify(eventSeatRepository, never()).deleteAll(any());
    }

    @Test
    public void shouldNotRemoveSeatsThatAreNotFree() {
        EventSector sector = seatedSectorWithSeats(1L, EventSeatStatus.SOLD);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(1L)).thenReturn(Optional.of(sector));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:1001")))
                .thenReturn(Collections.singletonList(null));

        assertThrows(IllegalStateException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(1L, List.of(1001L))));

        verify(eventSeatRepository, never()).deleteAll(any());
    }

    @Test
    public void shouldThrowWhenRemovingSeatsFromStandingSector() {
        EventSector standing = createEventSector(2L, standingSector, SectorType.STANDING, 100, 100);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(2L)).thenReturn(Optional.of(standing));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(2L, List.of(1L))));
    }

    @Test
    public void shouldThrowWhenSectorBelongsToAnotherEvent() {
        Event otherEvent = createMockEvent(2L, UUID.randomUUID());
        EventSector foreignSector = new EventSector(otherEvent, seatedSector, BigDecimal.TEN, SectorType.SEATED, 1);
        foreignSector.setEventSectorId(50L);
        foreignSector.setEventSeats(new ArrayList<>());

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(50L)).thenReturn(Optional.of(foreignSector));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(50L, List.of(1L))));
        verify(eventSeatRepository, never()).deleteAll(any());
    }

    @Test
    public void shouldThrowWhenEventSectorNotFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(77L, List.of(1L))));
    }

    @Test
    public void shouldThrowWhenSomeSeatsToRemoveDoNotExistInSector() {
        EventSector sector = seatedSectorWithSeats(1L, EventSeatStatus.FREE);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventSectorRepository.findById(1L)).thenReturn(Optional.of(sector));

        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(1L, List.of(1000L, 9999L))));
        verify(eventSeatRepository, never()).deleteAll(any());
    }

    @Test
    public void shouldThrowWhenRemoveRequestIsIncomplete() {
        assertThrows(IllegalArgumentException.class, () -> eventSectorService.removeEventSeats(userId, EVENT_ID, null));
        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(null, List.of(1L))));
        assertThrows(IllegalArgumentException.class, () ->
                eventSectorService.removeEventSeats(userId, EVENT_ID, removeRequest(1L, List.of())));
        verifyNoInteractions(eventRepository);
    }

    @Test
    public void shouldThrowAccessDeniedWhenRemovingSeatsFromNotOwnedEvent() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        assertThrows(AccessDeniedException.class, () ->
                eventSectorService.removeEventSeats(UUID.randomUUID(), EVENT_ID, removeRequest(1L, List.of(1L))));
        verifyNoInteractions(eventSectorRepository);
    }
}
