package org.ticketf_backend.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.rabbitmq.publisher.CartStandingExpirationEventPublisher;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.redis.CartStandingItemRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.request.AddToCartStanding;
import org.ticketf_backend.service.CartService;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.springframework.context.annotation.Import;
import org.ticketf_backend.config.RedisTestConfig;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@Import(RedisTestConfig.class)
class CartServiceRedisIntegrationTest {

    @Autowired
    private RedisContainer redisContainer;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CartService cartService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @MockitoBean
    private EventSeatRepository eventSeatRepository;

    @MockitoBean
    private EventSectorRepository eventSectorRepository;

    @MockitoBean
    private EventRepository eventRepository;

    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;

    @MockitoBean
    private CartStandingExpirationEventPublisher cartStandingExpirationEventPublisher;

    @BeforeEach
    void setUp() {
        var connectionFactory = redisTemplate.getConnectionFactory();
        if (connectionFactory != null) {
            connectionFactory.getConnection().serverCommands().flushAll();
        }
    }

    private EventSector createSector(Long eventSectorId, SectorType type, BigDecimal price, Integer availableTickets) {
        EventSector eventSector = new EventSector();
        eventSector.setEventSectorId(eventSectorId);
        eventSector.setSectorType(type);
        eventSector.setPrice(price);
        eventSector.setAvailableTickets(availableTickets);
        return eventSector;
    }

    private EventSeat mockEventSeat(Long eventSeatId, Long seatId, EventSector eventSector) {
        Seat seat = mock(Seat.class);
        when(seat.getSeatId()).thenReturn(seatId);

        EventSeat eventSeat = mock(EventSeat.class);
        when(eventSeat.getId()).thenReturn(eventSeatId);
        when(eventSeat.getEventSector()).thenReturn(eventSector);
        when(eventSeat.getStatus()).thenReturn(EventSeatStatus.FREE);
        when(eventSeat.getSeat()).thenReturn(seat);
        return eventSeat;
    }

    private Event mockPublishedEvent(Long eventId) {
        Event event = mock(Event.class);
        when(event.getEventId()).thenReturn(eventId);
        when(event.getEventStatus()).thenReturn(EventStatus.PUBLISHED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        return event;
    }

    private String availableTicketsKey(Long eventId, Long eventSectorId) {
        return "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
    }

    private String seatLockKey(Long eventId, Long seatId) {
        return "lock:event:" + eventId + ":seat:" + seatId;
    }

    private CartRedisModel readCart(String cartKey) throws JsonProcessingException {
        String cartJson = redisTemplate.opsForValue().get(cartKey);
        assertNotNull(cartJson, "Cart should exist in Redis");
        return objectMapper.readValue(cartJson, CartRedisModel.class);
    }

    @Test
    void shouldExecuteAddToCartLuaScriptAndSaveToRedis() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long seatId1 = 20L;
        Long seatId2 = 30L;
        String cartKey = "cart:" + loggedUserId;

        AddToCartRequest addToCartRequest = new AddToCartRequest();
        addToCartRequest.setEventId(eventId);
        addToCartRequest.setEventSeatsIds(List.of(10L, 20L));

        mockPublishedEvent(eventId);

        EventSector eventSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100);
        EventSeat eventSeat1 = mockEventSeat(10L, seatId1, eventSector);
        EventSeat eventSeat2 = mockEventSeat(20L, seatId2, eventSector);

        when(eventSeatRepository.findAllById(List.of(10L, 20L)))
                .thenReturn(List.of(eventSeat1, eventSeat2));

        cartService.addSeats(addToCartRequest, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertEquals(2, cart.getSeatedItems().size());
        assertTrue(cart.getStandingItems().isEmpty());
        assertNotNull(cart.getCartId());
        assertDoesNotThrow(() -> UUID.fromString(cart.getCartId()));
        assertEquals(0, new BigDecimal("400.00").compareTo(cart.getTemporaryTotalAmount()));
        assertEquals(loggedUserId.toString(), redisTemplate.opsForValue().get(seatLockKey(eventId, 10L)));
        assertEquals(loggedUserId.toString(), redisTemplate.opsForValue().get(seatLockKey(eventId, 20L)));
        verifyNoInteractions(cartStandingExpirationEventPublisher);
    }

    @Test
    void shouldKeepCartIdWhenAddingToExistingCart() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 14L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "10");

        mockPublishedEvent(eventId);
        EventSector seatedSector = createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100);
        EventSeat eventSeat = mockEventSeat(10L, 20L, seatedSector);
        when(eventSeatRepository.findAllById(List.of(10L))).thenReturn(List.of(eventSeat));
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId)))
                .thenReturn(List.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10)));

        AddToCartRequest seatedRequest = new AddToCartRequest();
        seatedRequest.setEventId(eventId);
        seatedRequest.setEventSeatsIds(List.of(10L));
        cartService.addSeats(seatedRequest, loggedUserId);

        String firstCartId = readCart(cartKey).getCartId();
        assertNotNull(firstCartId);

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(2);

        AddToCartRequest standingRequest = new AddToCartRequest();
        standingRequest.setEventId(eventId);
        standingRequest.setEventSeatsIds(List.of());
        standingRequest.setStandings(List.of(standing));
        cartService.addSeats(standingRequest, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertEquals(firstCartId, cart.getCartId());
        assertEquals(1, cart.getSeatedItems().size());
        assertEquals(1, cart.getStandingItems().size());
        verify(cartStandingExpirationEventPublisher, times(1))
                .sendCartStandingExpireEvent(loggedUserId, UUID.fromString(firstCartId), eventId, eventSectorId, 2);
    }

    @Test
    void shouldExecuteAddToCartLuaScriptForStandingOnly() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 5L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "10");

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(3);

        AddToCartRequest addToCartRequest = new AddToCartRequest();
        addToCartRequest.setEventId(eventId);
        addToCartRequest.setEventSeatsIds(List.of());
        addToCartRequest.setStandings(List.of(standing));

        mockPublishedEvent(eventId);
        when(eventSeatRepository.findAllById(List.of())).thenReturn(List.of());
        when(eventSectorRepository.findAllById(List.of(eventSectorId)))
                .thenReturn(List.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10)));

        cartService.addSeats(addToCartRequest, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertTrue(cart.getSeatedItems().isEmpty());
        assertEquals(1, cart.getStandingItems().size());
        assertEquals(eventSectorId, cart.getStandingItems().get(0).getEventSectorId());
        assertEquals(3, cart.getStandingItems().get(0).getQuantity());
        assertEquals(0, new BigDecimal("60").compareTo(cart.getTemporaryTotalAmount()));
        assertEquals("7", redisTemplate.opsForValue().get(availableTicketsKey(eventId, eventSectorId)));
        assertNotNull(cart.getCartId());
        verify(cartStandingExpirationEventPublisher, times(1))
                .sendCartStandingExpireEvent(loggedUserId, UUID.fromString(cart.getCartId()), eventId, eventSectorId, 3);
    }

    @Test
    void shouldNotLockSeatsWhenStandingRequestExceedsAvailableTickets() {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 6L;
        Long seatId = 77L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "2");

        AddToCartStanding standing = new AddToCartStanding();
        standing.setEventSectorId(eventSectorId);
        standing.setQuantity(3);

        AddToCartRequest addToCartRequest = new AddToCartRequest();
        addToCartRequest.setEventId(eventId);
        addToCartRequest.setEventSeatsIds(List.of(10L));
        addToCartRequest.setStandings(List.of(standing));

        mockPublishedEvent(eventId);
        EventSeat eventSeat = mockEventSeat(10L, seatId, createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200), 100));
        when(eventSeatRepository.findAllById(List.of(10L))).thenReturn(List.of(eventSeat));

        when(eventSectorRepository.findAllById(List.of(eventSectorId)))
                .thenReturn(List.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 10)));

        assertThrows(IllegalStateException.class, () -> cartService.addSeats(addToCartRequest, loggedUserId));

        assertNull(redisTemplate.opsForValue().get(cartKey));
        assertNull(redisTemplate.opsForValue().get(seatLockKey(eventId, seatId)));
        assertEquals("2", redisTemplate.opsForValue().get(availableTicketsKey(eventId, eventSectorId)));
        verifyNoInteractions(cartStandingExpirationEventPublisher);
    }

    @Test
    void shouldExecuteRemoveSeatLuaScriptAndSaveToRedis() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId1 = 10L;
        Long eventSeatId2 = 20L;
        Long seatId1 = 30L;
        Long seatId2 = 40L;
        BigDecimal price = BigDecimal.valueOf(400.00);
        String cartKey = "cart:" + loggedUserId;

        EventSeat eventSeat1 = mockEventSeat(eventSeatId1, seatId1, createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100));

        List<CartSeatedItemRedisModel> items = new ArrayList<>(List.of(
                new CartSeatedItemRedisModel(eventSeatId1, seatId1),
                new CartSeatedItemRedisModel(eventSeatId2, seatId2)
        ));

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                items,
                new ArrayList<>(),
                price
        );

        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));

        String lockKey1 = seatLockKey(eventId, seatId1);
        redisTemplate.opsForValue().set(lockKey1, String.valueOf(loggedUserId));

        when(eventSeatRepository.findById(eventSeatId1)).thenReturn(Optional.of(eventSeat1));
        cartService.removeSeat(eventId, eventSeatId1, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertNull(redisTemplate.opsForValue().get(lockKey1));
        assertEquals(0, new BigDecimal("200.00").compareTo(cart.getTemporaryTotalAmount()));
        assertEquals(List.of(eventSeatId2), cart.getEventSeatIds());
    }

    @Test
    void shouldDeleteCartWhenLastSeatIsRemoved() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 10L;
        Long seatId = 31L;
        String cartKey = "cart:" + loggedUserId;

        EventSeat eventSeat = mockEventSeat(eventSeatId, seatId, createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100));

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(List.of(new CartSeatedItemRedisModel(eventSeatId, seatId))),
                new ArrayList<>(),
                BigDecimal.valueOf(200.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));
        redisTemplate.opsForValue().set(seatLockKey(eventId, seatId), String.valueOf(loggedUserId));

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));
        cartService.removeSeat(eventId, eventSeatId, loggedUserId);

        assertNull(redisTemplate.opsForValue().get(cartKey));
        assertNull(redisTemplate.opsForValue().get(seatLockKey(eventId, seatId)));
    }

    @Test
    void shouldKeepStandingItemsWhenLastSeatIsRemoved() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 10L;
        Long seatId = 32L;
        Long eventSectorId = 7L;
        String cartKey = "cart:" + loggedUserId;

        EventSeat eventSeat = mockEventSeat(eventSeatId, seatId, createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100));

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(List.of(new CartSeatedItemRedisModel(eventSeatId, seatId))),
                new ArrayList<>(List.of(new CartStandingItemRedisModel(eventSectorId, 3))),
                BigDecimal.valueOf(260.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));
        redisTemplate.opsForValue().set(seatLockKey(eventId, seatId), String.valueOf(loggedUserId));

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));
        cartService.removeSeat(eventId, eventSeatId, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertTrue(cart.getSeatedItems().isEmpty());
        assertEquals(1, cart.getStandingItems().size());
        assertEquals(0, new BigDecimal("60.00").compareTo(cart.getTemporaryTotalAmount()));
    }

    @Test
    void shouldRejectRemovingSeatLockedByAnotherUser() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId = 10L;
        Long seatId = 33L;
        String cartKey = "cart:" + loggedUserId;

        EventSeat eventSeat = mockEventSeat(eventSeatId, seatId, createSector(1L, SectorType.SEATED, BigDecimal.valueOf(200.00), 100));

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(List.of(new CartSeatedItemRedisModel(eventSeatId, seatId))),
                new ArrayList<>(),
                BigDecimal.valueOf(200.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));
        redisTemplate.opsForValue().set(seatLockKey(eventId, seatId), String.valueOf(otherUserId));

        when(eventSeatRepository.findById(eventSeatId)).thenReturn(Optional.of(eventSeat));

        assertThrows(IllegalStateException.class, () -> cartService.removeSeat(eventId, eventSeatId, loggedUserId));

        assertEquals(1, readCart(cartKey).getSeatedItems().size());
        assertEquals(otherUserId.toString(), redisTemplate.opsForValue().get(seatLockKey(eventId, seatId)));
    }

    @Test
    void shouldExecuteRemoveStandingLuaScriptAndSaveToRedis() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 8L;
        Long otherEventSectorId = 9L;
        Long eventSeatId = 10L;
        Long seatId = 34L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "7");
        redisTemplate.opsForValue().set(availableTicketsKey(eventId, otherEventSectorId), "50");

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(List.of(new CartSeatedItemRedisModel(eventSeatId, seatId))),
                new ArrayList<>(List.of(
                        new CartStandingItemRedisModel(eventSectorId, 3),
                        new CartStandingItemRedisModel(otherEventSectorId, 2)
                )),
                BigDecimal.valueOf(300.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));

        when(eventSectorRepository.findById(eventSectorId))
                .thenReturn(Optional.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 7)));

        cartService.removeStanding(eventId, eventSectorId, loggedUserId);

        CartRedisModel cart = readCart(cartKey);

        assertEquals("10", redisTemplate.opsForValue().get(availableTicketsKey(eventId, eventSectorId)));
        assertEquals("50", redisTemplate.opsForValue().get(availableTicketsKey(eventId, otherEventSectorId)));
        assertEquals(1, cart.getSeatedItems().size());
        assertEquals(1, cart.getStandingItems().size());
        assertEquals(otherEventSectorId, cart.getStandingItems().get(0).getEventSectorId());
        assertEquals(0, new BigDecimal("240.00").compareTo(cart.getTemporaryTotalAmount()));
    }

    @Test
    void shouldDeleteCartWhenLastStandingIsRemoved() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 11L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "7");

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(),
                new ArrayList<>(List.of(new CartStandingItemRedisModel(eventSectorId, 3))),
                BigDecimal.valueOf(60.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));

        when(eventSectorRepository.findById(eventSectorId))
                .thenReturn(Optional.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 7)));

        cartService.removeStanding(eventId, eventSectorId, loggedUserId);

        assertNull(redisTemplate.opsForValue().get(cartKey));
        assertEquals("10", redisTemplate.opsForValue().get(availableTicketsKey(eventId, eventSectorId)));
    }

    @Test
    void shouldRejectRemovingStandingWhenSectorIsNotInCart() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSectorId = 12L;
        Long otherEventSectorId = 13L;
        String cartKey = "cart:" + loggedUserId;

        redisTemplate.opsForValue().set(availableTicketsKey(eventId, eventSectorId), "7");

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                UUID.randomUUID().toString(),
                new ArrayList<>(),
                new ArrayList<>(List.of(new CartStandingItemRedisModel(otherEventSectorId, 3))),
                BigDecimal.valueOf(60.00)
        );
        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));

        when(eventSectorRepository.findById(eventSectorId))
                .thenReturn(Optional.of(createSector(eventSectorId, SectorType.STANDING, BigDecimal.valueOf(20), 7)));

        assertThrows(IllegalStateException.class, () -> cartService.removeStanding(eventId, eventSectorId, loggedUserId));

        assertEquals("7", redisTemplate.opsForValue().get(availableTicketsKey(eventId, eventSectorId)));
        assertEquals(1, readCart(cartKey).getStandingItems().size());
    }
}