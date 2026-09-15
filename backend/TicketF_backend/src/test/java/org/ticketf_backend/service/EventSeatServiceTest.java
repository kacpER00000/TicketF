package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.SeatRepository;
import org.ticketf_backend.request.AddAllSeatsToEvent;
import org.ticketf_backend.request.AddSeatsBySeatNumbersToEvent;
import org.ticketf_backend.request.AddSeatsBySectorAndRowNumberToEvent;
import org.ticketf_backend.request.AddSeatsBySectorToEvent;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EventSeatServiceTest {

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private EventSeatService eventSeatService;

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

        Event event = new Event(
                "Event 1",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2),
                location,
                organizer,
                "Desc",
                "http://img",
                "img1"
        );
        event.setEventId(eventId);
        event.setEventStatus(EventStatus.DRAFT);
        ReflectionTestUtils.setField(event, "eventSeats", new ArrayList<>());

        return event;
    }

    @Test
    public void shouldGetSeatsByEventIdWithDynamicRedisStatus() {
        Long eventId = 1L;

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);
        seat1.setSector("A");
        seat1.setRowNumber(1);
        seat1.setSeatNumber(1);

        Seat seat2 = new Seat();
        seat2.setSeatId(11L);
        seat2.setSector("A");
        seat2.setRowNumber(1);
        seat2.setSeatNumber(2);

        EventSeat es1 = new EventSeat();
        es1.setId(100L);
        es1.setSeat(seat1);
        es1.setStatus(EventSeatStatus.FREE);
        es1.setPrice(BigDecimal.valueOf(50));

        EventSeat es2 = new EventSeat();
        es2.setId(101L);
        es2.setSeat(seat2);
        es2.setStatus(EventSeatStatus.FREE);
        es2.setPrice(BigDecimal.valueOf(50));

        when(eventSeatRepository.findByEvent_EventId(eventId)).thenReturn(List.of(es1, es2));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.multiGet(List.of("lock:event:1:seat:10", "lock:event:1:seat:11")))
                .thenReturn(Arrays.asList("LOCKED_USER_123", null));

        List<EventSeatDTO> dtos = eventSeatService.getSeatsByEventId(eventId);

        assertEquals(2, dtos.size());
        assertEquals(EventSeatStatus.RESERVED, dtos.get(0).getStatus()); // locked in redis
        assertEquals(EventSeatStatus.FREE, dtos.get(1).getStatus());    // not locked
    }

    @Test
    public void shouldAddAllSeatsSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);
        seat1.setSector("A");

        ReflectionTestUtils.setField(event.getLocation(), "seats", List.of(seat1));

        AddAllSeatsToEvent request = new AddAllSeatsToEvent();
        request.setPrice(BigDecimal.valueOf(100));

        EventSeat savedEventSeat = new EventSeat();
        savedEventSeat.setId(100L);
        savedEventSeat.setSeat(seat1);
        savedEventSeat.setPrice(BigDecimal.valueOf(100));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAssignedSeatIdsForEvent(eventId, List.of(10L))).thenReturn(Collections.emptyList());
        when(eventSeatRepository.saveAll(any())).thenReturn(List.of(savedEventSeat));

        List<EventSeatDTO> result = eventSeatService.addAllSeats(eventId, request, userId);

        assertEquals(1, result.size());
        assertEquals(EventSeatStatus.FREE, result.get(0).getStatus());
    }

    @Test
    public void shouldThrowExceptionWhenSeatsAlreadyAssigned() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);

        ReflectionTestUtils.setField(event.getLocation(), "seats", List.of(seat1));
        AddAllSeatsToEvent request = new AddAllSeatsToEvent();
        request.setPrice(BigDecimal.valueOf(100));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAssignedSeatIdsForEvent(eventId, List.of(10L))).thenReturn(List.of(10L));

        assertThrows(IllegalArgumentException.class, () -> eventSeatService.addAllSeats(eventId, request, userId));
    }

    @Test
    public void shouldThrowAccessDeniedExceptionWhenUserNotEventOrganizer() {
        UUID ownerUserId = UUID.randomUUID();
        UUID attackerUserId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, ownerUserId);

        AddAllSeatsToEvent request = new AddAllSeatsToEvent();
        request.setPrice(BigDecimal.valueOf(100));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(AccessDeniedException.class, () -> eventSeatService.addAllSeats(eventId, request, attackerUserId));
    }

    @Test
    public void shouldThrowIllegalStateExceptionWhenEventNotDraft() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);
        event.setEventStatus(EventStatus.PUBLISHED);

        AddAllSeatsToEvent request = new AddAllSeatsToEvent();
        request.setPrice(BigDecimal.valueOf(100));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () -> eventSeatService.addAllSeats(eventId, request, userId));
    }

    @Test
    public void shouldDeleteAllSeatsSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);

        EventSeat es1 = new EventSeat();
        es1.setId(100L);
        es1.setSeat(seat1);
        es1.setStatus(EventSeatStatus.FREE);

        event.getEventSeats().add(es1);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findALlByEvent_EventIdAndStatus(eventId, EventSeatStatus.FREE)).thenReturn(List.of(es1));

        List<EventSeatDTO> result = eventSeatService.deleteAllSeats(eventId, userId);

        verify(eventSeatRepository, times(1)).markAsUnavailableByIdIn(List.of(100L));
        assertEquals(0, result.size());
    }

    @Test
    public void shouldAddSeatsBySectorSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);

        AddSeatsBySectorToEvent request = new AddSeatsBySectorToEvent();
        request.setSector("A");
        request.setPrice(BigDecimal.valueOf(80));

        EventSeat savedEventSeat = new EventSeat();
        savedEventSeat.setId(100L);
        savedEventSeat.setSeat(seat1);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(seatRepository.findByLocation_LocationIdAndSector(10L, "A")).thenReturn(List.of(seat1));
        when(eventSeatRepository.findAssignedSeatIdsForEvent(eventId, List.of(10L))).thenReturn(Collections.emptyList());
        when(eventSeatRepository.saveAll(any())).thenReturn(List.of(savedEventSeat));

        List<EventSeatDTO> result = eventSeatService.addSeatsBySector(eventId, request, userId);

        assertEquals(1, result.size());
    }

    @Test
    public void shouldAddSeatsByRowNumberSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);

        AddSeatsBySectorAndRowNumberToEvent request = new AddSeatsBySectorAndRowNumberToEvent();
        request.setSector("A");
        request.setRowNumber(1);
        request.setPrice(BigDecimal.valueOf(80));

        EventSeat savedEventSeat = new EventSeat();
        savedEventSeat.setId(100L);
        savedEventSeat.setSeat(seat1);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(seatRepository.findByLocation_LocationIdAndSectorAndRowNumber(10L, "A", 1)).thenReturn(List.of(seat1));
        when(eventSeatRepository.findAssignedSeatIdsForEvent(eventId, List.of(10L))).thenReturn(Collections.emptyList());
        when(eventSeatRepository.saveAll(any())).thenReturn(List.of(savedEventSeat));

        List<EventSeatDTO> result = eventSeatService.addSeatsByRowNumber(eventId, request, userId);

        assertEquals(1, result.size());
    }

    @Test
    public void shouldAddSeatsBySeatNumberSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createMockEvent(eventId, userId);

        Seat seat1 = new Seat();
        seat1.setSeatId(10L);

        AddSeatsBySeatNumbersToEvent request = new AddSeatsBySeatNumbersToEvent();
        request.setSector("A");
        request.setRowNumber(1);
        request.setSeatNumbers(List.of(1));
        request.setPrice(BigDecimal.valueOf(80));

        EventSeat savedEventSeat = new EventSeat();
        savedEventSeat.setId(100L);
        savedEventSeat.setSeat(seat1);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(seatRepository.findByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(10L, "A", 1, List.of(1))).thenReturn(List.of(seat1));
        when(eventSeatRepository.findAssignedSeatIdsForEvent(eventId, List.of(10L))).thenReturn(Collections.emptyList());
        when(eventSeatRepository.saveAll(any())).thenReturn(List.of(savedEventSeat));

        List<EventSeatDTO> result = eventSeatService.addSeatsBySeatNumber(eventId, request, userId);

        assertEquals(1, result.size());
    }
}
