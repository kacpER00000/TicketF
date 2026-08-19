package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.UserRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final EventSeatRepository eventSeatRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional
    public OrderDTO createOrder(UUID loggedUserId){
        log.info("Creating order for user: {}", loggedUserId);
        String loggedUserCartKey = "cart:" + loggedUserId;
        if(!redisTemplate.hasKey(loggedUserCartKey)){
            log.warn("Cannot create order. Cart does not exist in Redis for user: {}", loggedUserId);
            throw new IllegalStateException("Cart is empty.");
        }
        CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(loggedUserCartKey);
        if(cart==null){
            log.warn("Cannot create order. Cart object is null for user: {}", loggedUserId);
            throw new IllegalStateException("Cart is empty.");
        }
        BigDecimal totalAmount = cart.getTemporaryTotalAmount();
        User loggedUser = getUserEntity(loggedUserId);
        Order order = new Order();
        order.setUser(loggedUser);
        order.setTotalAmount(totalAmount);
        order.setStatus("PENDING");
        loggedUser.addOrder(order);
        Order savedOrder=orderRepository.save(order);
        log.info("Order created successfully with ID: {}, amount: {}", savedOrder.getOrderId(), totalAmount);
        redisTemplate.expire(loggedUserCartKey, Duration.ofSeconds(300));
        updateTimer(cart.getEventId(),cart.getReservedSeats());
        return new OrderDTO(savedOrder.getOrderId());
    }

    @Transactional
    public void changeOrderStatus(UUID orderId, String status){
        log.info("Changing status of orderId: {} to {}", orderId, status);
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order does not exist"));
        if (order.getStatus().equals("PAID")) {
            log.info("Order {} is already PAID. Skipping status change.", orderId);
            return;
        }
        if (!status.equals("CANCELED") && !status.equals("PAID")) {
            log.warn("Invalid order status attempted: {} for orderId: {}", status, orderId);
            throw new IllegalArgumentException("Invalid order status");
        }
        order.setStatus(status);
        log.info("Order status updated successfully for orderId: {}", orderId);
    }

    private User getUserEntity(UUID loggedUserId){
        return userRepository.findById(loggedUserId).orElseThrow(() -> new NoSuchElementException("User with this id don't exist"));
    }

    private void updateTimer(Long eventId, List<Long> seats) {
        List<EventSeat> eventSeats = eventSeatRepository.findAllById(seats);
        for (EventSeat eventSeat : eventSeats) {
            String oldLockKey = "lock:event:" + eventId + ":seat:" + eventSeat.getSeat().getSeatId();
            redisTemplate.expire(oldLockKey, Duration.ofSeconds(300));
        }
    }
}
