package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.*;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.model.*;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.status.EventStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {
    private final RedisTemplate<String, Object> redisTemplate;
    private final EventSeatRepository eventSeatRepository;
    private final EventRepository eventRepository;
    private final ApplicationEventPublisher publisher;

    public CartDTO getCart(UUID loggedUserId) {
        log.info("Fetching cart for user: {}", loggedUserId);
        String cartKey = "cart:" + loggedUserId;
        CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
        if (cart == null) {
            log.warn("Cart is empty for user: {}", loggedUserId);
            throw new NoSuchElementException("Cart is empty");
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
        List<Long> eventSeatIds = addToCartRequest.getEventSeatsIds();
        List<EventSeat> seats = eventSeatRepository.findAllById(eventSeatIds);
        BigDecimal newItemsAmount = BigDecimal.ZERO;
        List<String> lockedKeys = new ArrayList<>();

        try {
            for (EventSeat eventSeat : seats) {
                if ("SOLD".equals(eventSeat.getStatus()) || "RESERVED".equals(eventSeat.getStatus())) {
                    log.warn("Seat {} is already {}", eventSeat.getId(), eventSeat.getStatus());
                    throw new IllegalStateException("Seat is already reserved");
                }

                Seat s = eventSeat.getSeat();
                Long seatId = s.getSeatId();
                String lockKey = "lock:event:" + eventId + ":seat:" + seatId;

                Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, true, Duration.ofSeconds(300));

                if (Boolean.FALSE.equals(acquired)) {
                    log.warn("Failed to acquire lock for seatId: {}, eventId: {}", seatId, eventId);
                    throw new IllegalStateException("Seat " + seatId + " is unavailable");
                }

                lockedKeys.add(lockKey);
                newItemsAmount = newItemsAmount.add(eventSeat.getPrice());
            }

            for (EventSeat eventSeat : seats) {
                publisher.publishEvent(new SeatLockedEvent(eventId, eventSeat.getSeat().getSeatId()));
            }
            String cartKey = "cart:" + loggedUserId;
            CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);

            if (cart != null) {
                cart.getReservedSeats().addAll(eventSeatIds);
                cart.setTemporaryTotalAmount(cart.getTemporaryTotalAmount().add(newItemsAmount));
                updateTimer(eventId, cart.getReservedSeats());
            } else {
                cart = new CartRedisModel(eventId, new ArrayList<>(eventSeatIds), newItemsAmount);
            }
            redisTemplate.opsForValue().set(cartKey, cart, Duration.ofSeconds(300));
            log.info("Successfully updated cart for user: {}", loggedUserId);

        } catch (Exception e) {
            log.error("Failed to add seats to cart for user: {}. Releasing locked keys.", loggedUserId, e);
            if (!lockedKeys.isEmpty()) {
                redisTemplate.delete(lockedKeys);
            }
            throw e;
        }
    }

    public void removeSeat(Long eventId, Long eventSeatId, UUID loggedUserId) {
        log.info("Removing seat: {} from event: {} for user: {}", eventSeatId, eventId, loggedUserId);
        String cartKey = "cart:" + loggedUserId;
        CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
        if (cart == null) {
            log.warn("Cannot remove seat. Cart is empty for user: {}", loggedUserId);
            throw new IllegalArgumentException("Your cart is empty.");
        }
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId)
                .orElseThrow(() -> new NoSuchElementException("Seat is not available in this event"));

        Long seatId = eventSeat.getSeat().getSeatId();
        String lockKey = "lock:event:" + eventId + ":seat:" + seatId;

        redisTemplate.delete(lockKey);
        cart.getReservedSeats().remove(Long.valueOf(eventSeatId));
        cart.setTemporaryTotalAmount(cart.getTemporaryTotalAmount().subtract(eventSeat.getPrice()));

        publisher.publishEvent(new SeatUnlockedEvent(eventId, seatId));

        if (cart.getReservedSeats().isEmpty()) {
            redisTemplate.delete(cartKey);
            log.info("Cart is now empty and deleted for user: {}", loggedUserId);
        } else {
            updateTimer(eventId, cart.getReservedSeats());
            redisTemplate.opsForValue().set(cartKey, cart, Duration.ofSeconds(300));
            log.info("Seat removed from cart for user: {}", loggedUserId);
        }
    }

    private CartDTO mapToDTO(CartRedisModel cart) {
        Event event = getEventEntity(cart.getEventId());

        CartDTO cartDTO = new CartDTO();
        cartDTO.setEvent(mapEventToDTO(event));

        List<SeatSummaryDTO> seats = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;

        List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getReservedSeats());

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

    private void updateTimer(Long eventId, List<Long> seats) {
        List<EventSeat> eventSeats = eventSeatRepository.findAllById(seats);
        for (EventSeat eventSeat : eventSeats) {
            String oldLockKey = "lock:event:" + eventId + ":seat:" + eventSeat.getSeat().getSeatId();
            redisTemplate.expire(oldLockKey, Duration.ofSeconds(300));
        }
    }
}