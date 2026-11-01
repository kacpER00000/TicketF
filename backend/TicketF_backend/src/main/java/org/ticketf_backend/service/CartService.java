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
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.publisher.CartStandingExpirationEventPublisher;
import org.ticketf_backend.redis.CartSeatedItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.redis.CartStandingItemRedisModel;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.EventSectorRepository;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.request.AddToCartStanding;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.EventStatus;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {
    private final StringRedisTemplate stringRedisTemplate;
    private final EventSeatRepository eventSeatRepository;
    private final EventSectorRepository eventSectorRepository;
    private final EventRepository eventRepository;
    private final RedisScript<String> addToCartScript;
    private final RedisScript<String> removeSeatFromCartScript;
    private final RedisScript<String> removeStandingFromCartScript;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher publisher;
    private final CartStandingExpirationEventPublisher cartStandingExpirationEventPublisher;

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

        Event event = getEventEntity(cart.getEventId());
        List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getEventSeatIds());
        List<EventSector> eventSectors = eventSectorRepository.findAllById(cart.getEventSectorIds());
        Map<Long, Integer> eventSectorQuantities = cart.getStandingItems().stream().collect(Collectors.toMap(CartStandingItemRedisModel::getEventSectorId, CartStandingItemRedisModel::getQuantity));
        return DTOMapper.toCartDTO(event, eventSeats, eventSectors, eventSectorQuantities);
    }

    public void addSeats(AddToCartRequest addToCartRequest, UUID loggedUserId) {
        Long eventId = addToCartRequest.getEventId();
        log.info("Adding seats to cart for user: {}, eventId: {}, seats: {}", loggedUserId, eventId, addToCartRequest.getEventSeatsIds());
        Event event = getEventEntity(eventId);
        if(!event.getEventStatus().equals(EventStatus.PUBLISHED)){
            log.warn("Attempt to add seats to non-published event: {}", eventId);
            throw new IllegalStateException("Event is not published");
        }
        List<Long> eventSeatIds = Optional.ofNullable(addToCartRequest.getEventSeatsIds()).orElse(List.of());
        List<EventSeat> seats = eventSeatRepository.findAllById(eventSeatIds);
        List<CartSeatedItemRedisModel> cartSeatedItems = new ArrayList<>();
        String cartKey =  "cart:" + loggedUserId;
        String cartId = UUID.randomUUID().toString();
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (EventSeat eventSeat : seats) {
            if (!eventSeat.getStatus().equals(EventSeatStatus.FREE)) {
                log.warn("Seat {} is already {}", eventSeat.getId(), eventSeat.getStatus());
                throw new IllegalStateException("Seat is already reserved");
            }
            cartSeatedItems.add(new CartSeatedItemRedisModel(
                    eventSeat.getId(),
                    eventSeat.getSeat().getSeatId()
            ));
            totalPrice = totalPrice.add(eventSeat.getEventSector().getPrice());
        }
        List<AddToCartStanding> standingRequests = Optional.ofNullable(addToCartRequest.getStandings()).orElse(List.of());
        List<Long> eventSectorIds = standingRequests.stream().map(AddToCartStanding::getEventSectorId).toList();
        List<EventSector> sectors = eventSectorRepository.findAllById(eventSectorIds);
        List<CartStandingItemRedisModel> cartStandingItems = new ArrayList<>();
        for(EventSector eventSector : sectors){
            Optional<AddToCartStanding> oStandingRequest = standingRequests.stream().filter(s -> s.getEventSectorId().equals(eventSector.getEventSectorId())).findFirst();
            if(oStandingRequest.isEmpty()){
                log.warn("Event sector {} not found in request", eventSector.getEventSectorId());
                throw new IllegalStateException("Event sector not found in request");
            }
            AddToCartStanding standing = oStandingRequest.get();
            if(standing.getQuantity() > eventSector.getAvailableTickets()){
                log.warn("Number of standing requests exceed available tickets {}", eventSector.getAvailableTickets());
                throw new IllegalStateException("Number of standing requests exceed available tickets");
            }
            cartStandingItems.add(new CartStandingItemRedisModel(
                    eventSector.getEventSectorId(),
                    standing.getQuantity()
            ));
            totalPrice = totalPrice.add(eventSector.getPrice().multiply(BigDecimal.valueOf(standing.getQuantity())));
        }

        try{
            String cartSeatedItemsJson = objectMapper.writeValueAsString(cartSeatedItems);
            String cartStandingItemsJson = objectMapper.writeValueAsString(cartStandingItems);
            cartId = executeCartScript(
                    addToCartScript,
                    List.of(cartKey, cartId),
                    cartSeatedItemsJson,
                    cartStandingItemsJson,
                    totalPrice.toString(),
                    eventId.toString(),
                    loggedUserId.toString()
            );
            for (EventSeat eventSeat : seats) {
                publisher.publishEvent(new SeatLockedEvent(eventId, eventSeat.getId()));
            }
            for(CartStandingItemRedisModel cartStandingItem : cartStandingItems){
                String currentAvailableTicketsKey = "event:" + event.getEventId() + ":eventSectorId:" + cartStandingItem.getEventSectorId() + ":availableTickets";
                String currentAvailableTicketsValue = stringRedisTemplate.opsForValue().get(currentAvailableTicketsKey);
                if(currentAvailableTicketsValue == null){
                    throw new IllegalStateException("AvailableTickets not found");
                }
                Integer currentAvailableTickets = Integer.valueOf(currentAvailableTicketsValue);
                publisher.publishEvent(new SectorStandingBookedEvent(eventId, cartStandingItem.getEventSectorId(), currentAvailableTickets));
                cartStandingExpirationEventPublisher.sendCartStandingExpireEvent(loggedUserId, UUID.fromString(cartId), addToCartRequest.getEventId(), cartStandingItem.getEventSectorId(), cartStandingItem.getQuantity());
            }
            log.info("Successfully updated cart for user: {}", loggedUserId);
        } catch (Exception e) {
            String message = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(e).getMessage();
            log.warn("Redis Lua add to cart script rejected the transaction: {}", message);
            throw new IllegalStateException(message, e);
        }
    }

    public void removeSeat(Long eventId, Long eventSeatId, UUID loggedUserId) {
        log.info("Removing seat: {} from event: {} for user: {}", eventSeatId, eventId, loggedUserId);
        EventSeat eventSeat = eventSeatRepository.findById(eventSeatId)
                .orElseThrow(() -> new NoSuchElementException("Seat is not available in this event"));

        Long seatId = eventSeat.getSeat().getSeatId();
        BigDecimal price = eventSeat.getEventSector().getPrice();
        executeCartScript(
                removeSeatFromCartScript,
                List.of(getCartKey(loggedUserId)),
                eventSeatId.toString(),
                seatId.toString(),
                price.toString(),
                eventId.toString(),
                loggedUserId.toString()
        );
        publisher.publishEvent(new SeatUnlockedEvent(eventId, eventSeatId));
    }

    public void removeStanding(Long eventId, Long eventSectorId, UUID loggedUserId) {
        log.info("Removing standing tickets of sector: {} from event: {} for user: {}", eventSectorId, eventId, loggedUserId);
        EventSector eventSector = eventSectorRepository.findById(eventSectorId)
                .orElseThrow(() -> new NoSuchElementException("Sector is not available in this event"));

        String availableTickets = executeCartScript(
                removeStandingFromCartScript,
                List.of(getCartKey(loggedUserId)),
                eventSectorId.toString(),
                eventSector.getPrice().toString(),
                eventId.toString()
        );
        publisher.publishEvent(new SectorStandingBookedEvent(eventId, eventSectorId, Integer.valueOf(availableTickets)));
    }

    private String executeCartScript(RedisScript<String> script, List<String> keys, String... args) {
        try {
            return stringRedisTemplate.execute(
                    script,
                    RedisSerializer.string(),
                    RedisSerializer.string(),
                    keys,
                    (Object[]) args
            );
        } catch (Exception e) {
            String message = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(e).getMessage();
            log.warn("Redis Lua cart script rejected the transaction: {}", message);
            throw new IllegalStateException(message, e);
        }
    }

    private String getCartKey(UUID userId) {
        return "cart:" + userId;
    }

    private Event getEventEntity(Long eventId){
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NoSuchElementException("Event with this ID does not exist"));
    }
}