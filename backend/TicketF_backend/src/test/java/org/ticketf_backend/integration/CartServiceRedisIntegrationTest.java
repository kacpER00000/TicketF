package org.ticketf_backend.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.redis.testcontainers.RedisContainer;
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
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.service.CartService;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;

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
    private EventRepository eventRepository;

    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;

    @Test
    void shouldExecuteAddToCartLuaScriptAndSaveToRedis() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;

        AddToCartRequest addToCartRequest = new AddToCartRequest();
        addToCartRequest.setEventId(eventId);
        addToCartRequest.setEventSeatsIds(List.of(10L, 20L));

        Event event = mock(Event.class);
        when(event.getEventId()).thenReturn(eventId);
        when(event.getEventStatus()).thenReturn(EventStatus.PUBLISHED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        Seat seat1 = mock(Seat.class);
        when(seat1.getSeatId()).thenReturn(20L);

        Seat seat2 = mock(Seat.class);
        when(seat2.getSeatId()).thenReturn(30L);

        EventSeat eventSeat1 = mock(EventSeat.class);
        when(eventSeat1.getId()).thenReturn(10L);
        when(eventSeat1.getPrice()).thenReturn(BigDecimal.valueOf(200.00));
        when(eventSeat1.getStatus()).thenReturn(EventSeatStatus.FREE);
        when(eventSeat1.getSeat()).thenReturn(seat1);

        EventSeat eventSeat2 = mock(EventSeat.class);
        when(eventSeat2.getId()).thenReturn(20L);
        when(eventSeat2.getPrice()).thenReturn(BigDecimal.valueOf(200.00));
        when(eventSeat2.getStatus()).thenReturn(EventSeatStatus.FREE);
        when(eventSeat2.getSeat()).thenReturn(seat2);

        when(eventSeatRepository.findAllById(List.of(10L, 20L)))
                .thenReturn(List.of(eventSeat1, eventSeat2));

        cartService.addSeats(addToCartRequest, loggedUserId);

        String cartKey = "cart:" + loggedUserId;
        String lockKey1 = "lock:event:" + eventId + ":seat:" + seat1.getSeatId();
        String lockKey2 = "lock:event:" + eventId + ":seat:" + seat2.getSeatId();

        String cartJson = redisTemplate.opsForValue().get(cartKey);
        String lock1Owner = redisTemplate.opsForValue().get(lockKey1);
        String lock2Owner = redisTemplate.opsForValue().get(lockKey2);

        CartRedisModel cart = objectMapper.readValue(cartJson, CartRedisModel.class);

        assertNotNull(cart);
        assertNotNull(lock1Owner);
        assertNotNull(lock2Owner);
    }

    @Test
    void shouldExecuteRemoveFromCartLuaScriptAndSaveToRedis() throws JsonProcessingException {
        UUID loggedUserId = UUID.randomUUID();
        Long eventId = 1L;
        Long eventSeatId1 = 10L;
        Long eventSeatId2 = 20L;
        Long seatId1 = 30L;
        Long seatId2 = 40L;
        BigDecimal price = BigDecimal.valueOf(400.00);
        String cartKey = "cart:" + loggedUserId;

        Seat seat1 = mock(Seat.class);
        when(seat1.getSeatId()).thenReturn(seatId1);

        EventSeat eventSeat1 = mock(EventSeat.class);
        when(eventSeat1.getId()).thenReturn(eventSeatId1);
        when(eventSeat1.getPrice()).thenReturn(BigDecimal.valueOf(200.00));
        when(eventSeat1.getSeat()).thenReturn(seat1);

        List<CartItemRedisModel> items = new ArrayList<>(List.of(
                new CartItemRedisModel(eventSeatId1, seatId1),
                new CartItemRedisModel(eventSeatId2, seatId2)
        ));

        CartRedisModel initialCart = new CartRedisModel(
                eventId,
                items,
                price
        );

        redisTemplate.opsForValue().set(cartKey, objectMapper.writeValueAsString(initialCart));

        String lockKey1 = "lock:event:" + eventId + ":seat:" + seat1.getSeatId();
        redisTemplate.opsForValue().set(lockKey1, String.valueOf(loggedUserId));


        when(eventSeatRepository.findById(eventSeatId1)).thenReturn(Optional.of(eventSeat1));
        cartService.removeSeat(eventId, eventSeatId1, loggedUserId);

        String cartJson = redisTemplate.opsForValue().get(cartKey);
        String lock1Owner = redisTemplate.opsForValue().get(lockKey1);

        CartRedisModel cart = objectMapper.readValue(cartJson, CartRedisModel.class);

        assertNotNull(cart);
        assertNull(lock1Owner);
        assertEquals(0, new BigDecimal("200.00").compareTo(cart.getTemporaryTotalAmount()));
        assertFalse(cart.getEventSeatIds().stream().anyMatch(eventSeatId -> eventSeatId.equals(eventSeatId1)));
    }
}