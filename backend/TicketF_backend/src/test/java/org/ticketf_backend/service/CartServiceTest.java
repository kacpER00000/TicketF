package org.ticketf_backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.publisher.CartStandingExpirationEventPublisher;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.request.AddToCartStanding;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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
    private EventSectorRepository eventSectorRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RedisScript<String> addToCartScript;

    @Mock
    private RedisScript<String> removeSeatFromCartScript;

    @Mock
    private RedisScript<String> removeStandingFromCartScript;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ApplicationEventPublisher publisher;

    @Mock
    private CartStandingExpirationEventPublisher cartStandingExpirationEventPublisher;

    private CartService cartService;

    @BeforeEach
    public void setUp() {
        cartService = new CartService(
                stringRedisTemplate,
                eventSeatRepository,
                eventSectorRepository,
                eventRepository,
                addToCartScript,
                removeSeatFromCartScript,
                removeStandingFromCartScript,
                objectMapper,
                publisher,
                cartStandingExpirationEventPublisher
        );
    }

    private boolean isAddToCartKeys(List<?> keys, UUID userId) {
        return keys.size() == 2
                && keys.get(0).equals("cart:" + userId)
                && UUID.fromString(keys.get(1).toString()) != null;
    }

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

    private EventSector createSector(Long eventSectorId, SectorType type, BigDecimal price, Integer availableTickets) {
        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(eventSectorId);
        eventSector.setSectorType(type);
        eventSector.setPrice(price);
        eventSector.setAvailableTickets(availableTickets);
        return eventSector;
    }

    private EventSeat createEventSeat(Long eventSeatId, Long seatId, EventSector eventSector, EventSeatStatus status) {
        Seat seat = new Seat();
        seat.setSeatId(seatId);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setId(eventSeatId);
        eventSeat.setSeat(seat);
        eventSeat.setEventSector(eventSector);
        eventSeat.setStatus(status);
        return eventSeat;
    }

    @Test
    public void shouldGetCartSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;
        Long seatId = 10L;

        CartSeatedItemRedisModel item = new CartSeatedItemRedisModel(eventSeatId, seatId);
        CartRedisModel cartRedisModel = new CartRedisModel();
        cartRedisModel.setEventId(eventId);
        cartRedisModel.setSeatedItems(List.of(item));
        cartRedisModel.setTemporaryTotalAmount(BigDecimal.valueOf(50));

        Event event = createPublishedEvent(eventId);

        EventSector eventSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(50), 100);
        EventSeat eventSeat = createEventSeat(eventSeatId, seatId, eventSector, EventSeatStatus.FREE);
        Seat seat = eventSeat.getSeat();
        Sector sector = new Sector();
        sector.setName("A");
        eventSector.setSector(sector);
        seat.setSector(sector);
        seat.setRowNumber(1);
        seat.setSeatNumber(1);

        String jsonString = "{\"eventId\":1,\"seatedItems\":[{\"eventSeatId\":100,\"seatId\":10}],\"standingItems\":[],\"temporaryTotalAmount\":50}";

        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cart:" + userId)).thenReturn(jsonString);
        when(objectMapper.readValue(jsonString, CartRedisModel.class)).thenReturn(cartRedisModel);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));
        when(eventSectorRepository.findAllById(List.of())).thenReturn(List.of());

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
        EventSector eventSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(100), 100);
        EventSeat eventSeat = createEventSeat(eventSeatId, seatId, eventSector, EventSeatStatus.FREE);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of(eventSeatId));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of(eventSeatId))).thenReturn(List.of(eventSeat));
        when(objectMapper.writeValueAsString(any())).thenReturn("[]");

        assertDoesNotThrow(() -> cartService.addSeats(request, userId));

        verify(stringRedisTemplate, times(1)).execute(
                eq(addToCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                argThat((List<String> keys) -> isAddToCartKeys(keys, userId)),
                eq("[]"), eq("[]"), eq("100"), eq(eventId.toString()), eq(userId.toString())
        );
        verify(publisher, times(1)).publishEvent(any(SeatLockedEvent.class));
        verifyNoInteractions(cartStandingExpirationEventPublisher);
    }

    @Test
    public void shouldAddStandingToCartAndMultiplyPriceByQuantity() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        Event event = createPublishedEvent(eventId);
        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10);

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(3);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of());
        request.setStandings(List.of(standing));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId))).thenReturn(List.of(eventSector));
        when(objectMapper.writeValueAsString(any())).thenReturn("[]");
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets")).thenReturn("7");
        UUID cartId = UUID.randomUUID();
        when(stringRedisTemplate.execute(
                eq(addToCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                argThat((List<String> keys) -> isAddToCartKeys(keys, userId)),
                eq("[]"), eq("[]"), eq("60"), eq(eventId.toString()), eq(userId.toString())
        )).thenReturn(cartId.toString());

        assertDoesNotThrow(() -> cartService.addSeats(request, userId));

        verify(publisher, times(1)).publishEvent(new SectorStandingBookedEvent(eventId, eventSectorId, 7));
        verify(publisher, never()).publishEvent(any(SeatLockedEvent.class));
        verify(cartStandingExpirationEventPublisher, times(1))
                .sendCartStandingExpireEvent(userId, cartId, eventId, eventSectorId, 3);
    }

    @Test
    public void shouldUseCartIdReturnedByScriptWhenCartAlreadyExists() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        Event event = createPublishedEvent(eventId);
        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10);

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(2);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of());
        request.setStandings(List.of(standing));

        UUID existingCartId = UUID.randomUUID();

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId))).thenReturn(List.of(eventSector));
        when(objectMapper.writeValueAsString(any())).thenReturn("[]");
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets")).thenReturn("8");
        when(stringRedisTemplate.execute(
                eq(addToCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                argThat((List<String> keys) -> isAddToCartKeys(keys, userId)),
                eq("[]"), eq("[]"), eq("40"), eq(eventId.toString()), eq(userId.toString())
        )).thenReturn(existingCartId.toString());

        assertDoesNotThrow(() -> cartService.addSeats(request, userId));

        verify(cartStandingExpirationEventPublisher, times(1))
                .sendCartStandingExpireEvent(userId, existingCartId, eventId, eventSectorId, 2);
    }

    @Test
    public void shouldThrowExceptionWhenExpirationEventCannotBeSent() throws Exception {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        Event event = createPublishedEvent(eventId);
        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10);

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(3);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of());
        request.setStandings(List.of(standing));

        UUID cartId = UUID.randomUUID();

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId))).thenReturn(List.of(eventSector));
        when(objectMapper.writeValueAsString(any())).thenReturn("[]");
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets")).thenReturn("7");
        when(stringRedisTemplate.execute(
                eq(addToCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                argThat((List<String> keys) -> isAddToCartKeys(keys, userId)),
                eq("[]"), eq("[]"), eq("60"), eq(eventId.toString()), eq(userId.toString())
        )).thenReturn(cartId.toString());
        doThrow(new RuntimeException("RabbitMQ unavailable")).when(cartStandingExpirationEventPublisher)
                .sendCartStandingExpireEvent(userId, cartId, eventId, eventSectorId, 3);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> cartService.addSeats(request, userId));

        assertEquals("RabbitMQ unavailable", ex.getMessage());
    }

    @Test
    public void shouldThrowExceptionWhenStandingQuantityExceedsAvailableTickets() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        Event event = createPublishedEvent(eventId);
        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 2);

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(3);

        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(eventId);
        request.setEventSeatsIds(List.of());
        request.setStandings(List.of(standing));

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId))).thenReturn(List.of(eventSector));

        assertThrows(IllegalStateException.class, () -> cartService.addSeats(request, userId));

        verifyNoInteractions(publisher, cartStandingExpirationEventPublisher);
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

        EventSector eventSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(100), 100);
        EventSeat eventSeat = createEventSeat(eventSeatId, seatId, eventSector, EventSeatStatus.FREE);

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));

        assertDoesNotThrow(() -> cartService.removeSeat(eventId, eventSeatId, userId));

        verify(stringRedisTemplate, times(1)).execute(
                eq(removeSeatFromCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                eq(List.of("cart:" + userId)),
                eq(eventSeatId.toString()), eq(seatId.toString()), eq("100"), eq(eventId.toString()), eq(userId.toString())
        );
        verify(publisher, times(1)).publishEvent(new SeatUnlockedEvent(eventId, eventSeatId));
    }

    @Test
    public void shouldThrowExceptionWhenRemovingNonExistentEventSeat() {
        UUID userId = UUID.randomUUID();
        when(eventSeatRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> cartService.removeSeat(1L, 999L, userId));

        verifyNoInteractions(stringRedisTemplate, publisher);
    }

    @Test
    public void shouldNotPublishEventWhenRemoveSeatScriptIsRejected() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 100L;

        EventSector eventSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(100), 100);
        EventSeat eventSeat = createEventSeat(eventSeatId, 10L, eventSector, EventSeatStatus.FREE);

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));
        when(stringRedisTemplate.execute(
                eq(removeSeatFromCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                eq(List.of("cart:" + userId)),
                eq(eventSeatId.toString()), eq("10"), eq("100"), eq(eventId.toString()), eq(userId.toString())
        )).thenThrow(new RuntimeException("Your cart is empty"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> cartService.removeSeat(eventId, eventSeatId, userId));

        assertEquals("Your cart is empty", ex.getMessage());
        verifyNoInteractions(publisher);
    }

    @Test
    public void shouldRemoveStandingFromCartSuccessfully() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 7);

        when(eventSectorRepository.findById(eventSectorId)).thenReturn(Optional.of(eventSector));
        when(stringRedisTemplate.execute(
                eq(removeStandingFromCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                eq(List.of("cart:" + userId)),
                eq(eventSectorId.toString()), eq("20"), eq(eventId.toString())
        )).thenReturn("10");

        assertDoesNotThrow(() -> cartService.removeStanding(eventId, eventSectorId, userId));

        verify(publisher, times(1)).publishEvent(new SectorStandingBookedEvent(eventId, eventSectorId, 10));
    }

    @Test
    public void shouldThrowExceptionWhenRemovingStandingOfNonExistentSector() {
        UUID userId = UUID.randomUUID();
        when(eventSectorRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> cartService.removeStanding(1L, 999L, userId));

        verifyNoInteractions(stringRedisTemplate, publisher);
    }

    @Test
    public void shouldNotPublishEventWhenRemoveStandingScriptIsRejected() {
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;

        EventSector eventSector = createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 7);

        when(eventSectorRepository.findById(eventSectorId)).thenReturn(Optional.of(eventSector));
        when(stringRedisTemplate.execute(
                eq(removeStandingFromCartScript), any(RedisSerializer.class), any(RedisSerializer.class),
                eq(List.of("cart:" + userId)),
                eq(eventSectorId.toString()), eq("20"), eq(eventId.toString())
        )).thenThrow(new RuntimeException("Sector 5 is not in your cart"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> cartService.removeStanding(eventId, eventSectorId, userId));

        assertEquals("Sector 5 is not in your cart", ex.getMessage());
        verifyNoInteractions(publisher);
    }
}
