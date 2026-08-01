package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.dto.SeatDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Seat;
import org.ticketf_backend.redis.SeatRedisModel;
import org.ticketf_backend.repository.EventSeatRepository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartService {
    private final RedisTemplate<String, Object> redisTemplate;
    private final EventSeatRepository eventSeatRepository;
    private final ApplicationEventPublisher publisher;

    public CartDTO getCart(UUID loggedUserId) {
        String cartKey = "cart:" + loggedUserId;
        CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
        if(cart == null) {
            throw new NoSuchElementException("Cart is empty");
        }
        CartDTO cartDTO = new CartDTO();
        cartDTO.setTotalAmount(cart.getTemporaryTotalAmount());
        List<SeatDTO> seats = cart.getReservedSeats().stream().map( s -> new SeatDTO(s.getSector(),s.getRowNumber(),s.getSeatNumber(),s.getEventName(),s.getLocationName())).toList();
        cartDTO.setSeats(seats);
        return cartDTO;
    }

    public void addSeats(List<Long> eventSeatIds, UUID loggedUserId) {
        List<EventSeat> seats = eventSeatRepository.findAllById(eventSeatIds);
        Float newItemsAmount = 0f;
        List<SeatRedisModel> newSeatModels = new ArrayList<>();

        for (EventSeat eventSeat : seats) {
            if (eventSeat.getStatus().equals("SOLD") || eventSeat.getStatus().equals("RESERVED")) {
                throw new IllegalStateException("Seat is already reserved");
            }
            Seat s = eventSeat.getSeat();
            Long eventId = eventSeat.getEvent().getEventId();
            Long seatId = s.getSeatId();
            String lockKey = "lock:event:" + eventId + ":seat:" + seatId;
            if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))) {
                throw new IllegalStateException("Seat is unavailable");
            }
        }
        for(EventSeat eventSeat : seats){
            Seat s = eventSeat.getSeat();
            Long eventId = eventSeat.getEvent().getEventId();
            Long seatId = s.getSeatId();
            String lockKey = "lock:event:" + eventId + ":seat:" + seatId;
            SeatRedisModel seatRedisModel = new SeatRedisModel(
                    eventSeat.getId(), seatId, eventId, eventSeat.getEvent().getName(),
                    s.getLocation().getName(), s.getSector(), s.getRowNumber(), s.getSeatNumber(), eventSeat.getPrice()
            );
            newSeatModels.add(seatRedisModel);
            newItemsAmount += eventSeat.getPrice();
            redisTemplate.opsForValue().set(lockKey, true, Duration.ofSeconds(300));
            publisher.publishEvent(new SeatLockedEvent(eventId,seatId));
        }
        String cartKey = "cart:" + loggedUserId;
        CartRedisModel cart;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cartKey))) {
            cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
            cart.getReservedSeats().addAll(newSeatModels);
            cart.setTemporaryTotalAmount(cart.getTemporaryTotalAmount() + newItemsAmount);
            updateTimer(cart.getReservedSeats());
        } else {
            cart = new CartRedisModel(loggedUserId, newSeatModels, newItemsAmount);
        }
        redisTemplate.opsForValue().set(cartKey, cart, Duration.ofSeconds(300));
    }

    public void removeSeat(Long eventSeatId, UUID loggedUserId) {
        String cartKey = "cart:" + loggedUserId;
        CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
        if (cart == null) {
            throw new IllegalArgumentException("Your cart is empty.");
        }
        SeatRedisModel seatToRemove = cart.getReservedSeats().stream()
                .filter(seat -> seat.getEventSeatId().equals(eventSeatId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("This seat is not in cart"));
        Long eventId = seatToRemove.getEventId();
        Long seatId = seatToRemove.getSeatId();
        String lockKey = "lock:event:" + eventId + ":seat:" + seatId;
        redisTemplate.delete(lockKey);
        cart.getReservedSeats().remove(seatToRemove);
        cart.setTemporaryTotalAmount(cart.getTemporaryTotalAmount() - seatToRemove.getPrice());
        publisher.publishEvent(new SeatUnlockedEvent(eventId,seatId));
        if (cart.getReservedSeats().isEmpty()) {
            redisTemplate.delete(cartKey);
        } else {
            updateTimer(cart.getReservedSeats());
            redisTemplate.opsForValue().set(cartKey, cart, Duration.ofSeconds(300));
        }
    }

    private void updateTimer(List<SeatRedisModel> seatRedisModels) {
        for (SeatRedisModel seat : seatRedisModels) {
            String oldLockKey = "lock:event:" + seat.getEventId() + ":seat:" + seat.getSeatId();
            redisTemplate.expire(oldLockKey, Duration.ofSeconds(300));
        }
    }
}
