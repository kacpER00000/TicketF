package org.ticketf_backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.*;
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
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {
    private final StringRedisTemplate stringRedisTemplate;
    private final EventSeatRepository eventSeatRepository;
    private final EventRepository eventRepository;
    private final RedisScript<String> addToCartScript;
    private final RedisScript<String> removeFromCartScript;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher publisher;

    public CartDTO getCart(UUID loggedUserId) {
        log.info("Fetching cart for user: {}", loggedUserId);
        String loggedUserCartKey = "cart:" + loggedUserId;
        String cartJson = stringRedisTemplate.opsForValue().get(loggedUserCartKey);
        if (cartJson == null) {
            throw new IllegalStateException("Cart is empty");
        }
        CartRedisModel cart;
        try {
            cart = objectMapper.readValue(cartJson, CartRedisModel.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize cart", e);
            throw new RuntimeException("Internal server error");
        }
        return mapToDTO(cart);
    }

    public void addSeats(AddToCartRequest addToCartRequest, UUID loggedUserId) {
        Long eventId = addToCartRequest.getEventId();
        log.info("Adding seats to cart for user: {}, eventId: {}, seats: {}", loggedUserId, eventId, addToCartRequest.getEventSeatsIds());
        Event event = getEventEntity(eventId);
        if(!event.getEventStatus().equals(EventStatus.PUBLISHED)){
            log.warn("Attempt to add seats to non-published event: {}", eventId);
            throw new IllegalStateException("Event is not published");
        }
        List<Long> eventSeatIds = addToCartRequest.getEventSeatsIds().stream().sorted().toList();
        List<EventSeat> seats = eventSeatRepository.findAllById(eventSeatIds);
        List<CartItemRedisModel> cartItems = new ArrayList<>();
        String cartKey =  "cart:" + loggedUserId;
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (EventSeat eventSeat : seats) {
            if (eventSeat.getStatus() == EventSeatStatus.SOLD || eventSeat.getStatus() == EventSeatStatus.RESERVED) {
                log.warn("Seat {} is already {}", eventSeat.getId(), eventSeat.getStatus());
                throw new IllegalStateException("Seat is already reserved");
            }
            cartItems.add(new CartItemRedisModel(
                    eventSeat.getId(),
                    eventSeat.getSeat().getSeatId()
            ));
            totalPrice = totalPrice.add(eventSeat.getPrice());
        }
        try{
            String cartItemsJson = objectMapper.writeValueAsString(cartItems);
            stringRedisTemplate.execute(
                    addToCartScript,
                    RedisSerializer.string(),
                    RedisSerializer.string(),
                    Collections.singletonList(cartKey),
                    cartItemsJson,
                    totalPrice.toString(),
                    eventId.toString(),
                    loggedUserId.toString()
            );
            for (EventSeat eventSeat : seats) {
                publisher.publishEvent(new SeatLockedEvent(eventId, eventSeat.getSeat().getSeatId()));
            }
            log.info("Successfully updated cart for user: {}", loggedUserId);
        } catch (Exception e) {
            log.warn("Redis Lua add to cart script rejected the transaction: {}", e.getMessage());
            throw new IllegalStateException(e.getMessage());
        }
    }

    public void removeSeat(Long eventId, Long eventSeatId, UUID loggedUserId) {
        log.info("Removing seat: {} from event: {} for user: {}", eventSeatId, eventId, loggedUserId);
        String cartKey = "cart:" + loggedUserId;
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId)
                .orElseThrow(() -> new NoSuchElementException("Seat is not available in this event"));

        Long seatId = eventSeat.getSeat().getSeatId();
        try{
            stringRedisTemplate.execute(
                    removeFromCartScript,
                    RedisSerializer.string(),
                    RedisSerializer.string(),
                    Collections.singletonList(cartKey),
                    eventSeatId.toString(),
                    seatId.toString(),
                    eventSeat.getPrice().toString(),
                    eventId.toString(),
                    loggedUserId.toString()
            );
            publisher.publishEvent(new SeatUnlockedEvent(eventId, seatId));
        } catch (Exception e) {
            log.warn("Redis Lua remove from cart script rejected the transaction: {}", e.getMessage());
            throw new IllegalStateException(e.getMessage());
        }
    }

    private CartDTO mapToDTO(CartRedisModel cart) {
        Event event = getEventEntity(cart.getEventId());

        CartDTO cartDTO = new CartDTO();
        cartDTO.setEvent(mapEventToDTO(event));

        List<SeatSummaryDTO> seats = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;

        List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getEventSeatIds());

        for (EventSeat eventSeat : eventSeats) {
            BigDecimal price = eventSeat.getPrice();
            totalPrice = totalPrice.add(price);
            Seat seat = eventSeat.getSeat();
            seats.add(
                    new SeatSummaryDTO(
                            seat.getSeatId(),
                            seat.getSector(),
                            seat.getRowNumber(),
                            seat.getSeatNumber(),
                            price
                    )
            );
        }

        cartDTO.setSeats(seats);
        cartDTO.setTotalAmount(totalPrice);
        return cartDTO;
    }

    private Event getEventEntity(Long eventId){
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
    }

    private EventSummaryDTO mapEventToDTO(Event event) {
        return new EventSummaryDTO(
                event.getEventId(),
                event.getName(),
                event.getStartDate(),
                event.getEndDate(),
                event.getImgId(),
                event.getImgUrl(),
                mapLocationToSummaryDTO(event.getLocation()),
                event.getEventStatus(),
                event.getDescription()
        );
    }

    private LocationSummaryDTO mapLocationToSummaryDTO(Location location) {
        City city = location.getCity();
        return new LocationSummaryDTO(
                location.getLocationId(),
                location.getName(),
                location.getStreet(),
                new CityDTO(
                        city.getCityId(),
                        city.getCityCode(),
                        city.getCityName()
                ),
                location.getImgId(),
                location.getImgUrl()
        );
    }
}