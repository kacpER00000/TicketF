package org.ticketf_backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private EventSeatRepository eventSeatRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RedisScript<String> addToCartScript;

    @Mock
    private RedisScript<String> removeFromCartScript;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ApplicationEventPublisher publisher;

    @InjectMocks
    private CartService cartService;

    private Event createPublishedEvent(Long eventId) {
        City city = new City("00-001", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);

        Location location = new Location(city, "Main St", "Arena", "http://locImg", "locImg1");
        location.setLocationId(10L);

        Organizer organizer = new Organizer("Org", "Full Org", "http://orgImg", "orgImg1");
        organizer.setOrganizerId(20L);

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
        event.setEventStatus(EventStatus.PUBLISHED);
        return event;
    }

    @Test
    public void shouldGetCartSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;

        CartItemRedisModel item = new CartItemRedisModel(eventSeatId, seatId);
        CartRedisModel cartRedisModel = new CartRedisModel();
        cartRedisModel.setEventId(eventId);
        cartRedisModel.setItems(List.of(item));
        cartRedisModel.setTemporaryTotalAmount(BigDecimal.valueOf(50));

        Event event = createPublishedEvent(eventId);

        Seat seat = new Seat();
        seat.setSeatId(seatId);
        seat.setSector("A");
        seat.setRowNumber(1);
        seat.setSeatNumber(1);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setEvent(event);
        eventSeat.setSeat(seat);
        eventSeat.setPrice(BigDecimal.valueOf(50));

        String jsonString = "{\"eventId\":1,\"items\":[{\"eventSeatId\":100,\"seatId\":10}],\"temporaryTotalAmount\":50}";

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:" + userId)).thenReturn(jsonString);
        when(objectMapper.readValue(jsonString, CartRedisModel.class)).thenReturn(cartRedisModel);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));

        CartDTO cartDTO = cartService.getCart(userId);

        assertNotNull(cartDTO);
        assertEquals(BigDecimal.valueOf(50), cartDTO.getTotalAmount());
        assertEquals(1, cartDTO.getSeats().size());
        assertEquals(seatId, cartDTO.getSeats().get(0).getSeatId());
    }

    @Test
    public void shouldThrowExceptionWhenCartIsEmptyInRedis() {
        UUID userId = UUID.randomUUID();
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:" + userId)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> cartService.getCart(userId));
    }

    @Test
    public void shouldAddSeatsToCartSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;

        Event event = createPublishedEvent(eventId);

        Seat seat = new Seat();
        seat.setSeatId(seatId);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setSeat(seat);
        eventSeat.setStatus(EventSeatStatus.FREE);
        eventSeat.setPrice(BigDecimal.valueOf(100));

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of(eventSeatId));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));
        when(objectMapper.writeValueAsString(any())).thenReturn("[{\"eventSeatId\":100,\"seatId\":10}]");

        assertDoesNotThrow(() -> cartService.addSeats(request, userId));

        verify(publisher, times(1)).publishEvent(any(SeatLockedEvent.class));
    }

    @Test
    public void shouldThrowExceptionWhenAddingSeatsToNonPublishedEvent() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Event event = createPublishedEvent(eventId);
        event.setEventStatus(EventStatus.DRAFT);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of(100L));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        assertThrows(IllegalStateException.class, () -> cartService.addSeats(request, userId));
    }

    @Test
    public void shouldThrowExceptionWhenAddingAlreadyReservedSeat() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;

        Event event = createPublishedEvent(eventId);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setStatus(EventSeatStatus.SOLD);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of(eventSeatId));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));

        assertThrows(IllegalStateException.class, () -> cartService.addSeats(request, userId));
    }

    @Test
    public void shouldRemoveSeatFromCartSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;

        Seat seat = new Seat();
        seat.setSeatId(seatId);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setSeat(seat);
        eventSeat.setPrice(BigDecimal.valueOf(100));

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));

        assertDoesNotThrow(() -> cartService.removeSeat(eventId, eventSeatId, userId));

        verify(publisher, times(1)).publishEvent(any(SeatUnlockedEvent.class));
    }

    @Test
    public void shouldThrowExceptionWhenRemovingNonExistentEventSeat() {
        UUID userId = UUID.randomUUID();
        when(eventSeatRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> cartService.removeSeat(1L, 999L, userId));
    }
}
