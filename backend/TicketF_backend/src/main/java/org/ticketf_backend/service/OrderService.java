package org.ticketf_backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.CreateOrderDTO;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.event.OrderCreatedEvent;
import org.ticketf_backend.event.OrderExpiredEvent;
import org.ticketf_backend.event.PaymentCancelledEvent;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.*;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.redis.CartStandingItemRedisModel;
import org.ticketf_backend.repository.*;
import org.ticketf_backend.status.OrderStatus;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final OrderItemRepository orderItemRepository;
    private final EventSeatRepository eventSeatRepository;
    private final UserRepository userRepository;
    private final EventSectorRepository eventSectorRepository;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ApplicationEventPublisher publisher;

    @Transactional(readOnly = true)
    public OrderDTO getOrderById(UUID orderId, UUID loggedUserId) {
        log.info("Fetching order by ID: {} for user: {}", orderId, loggedUserId);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NoSuchElementException("Order with id " + orderId + " does not exist"));

        User user = order.getUser();
        if (user == null || !user.getUserId().equals(loggedUserId)) {
            log.warn("Invalid logged user ID: {} for orderId: {}", loggedUserId, orderId);
            throw new IllegalAccessError("Invalid logged user ID");
        }

        return DTOMapper.toOrderDTO(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDTO> getUserOrders(UUID loggedUserId) {
        log.info("Fetching all orders for user: {}", loggedUserId);
        List<Order> orders = orderRepository.findByUser_UserId(loggedUserId);
        return orders.stream()
                .map(DTOMapper::toOrderDTO)
                .toList();
    }

    @Transactional
    public CreateOrderDTO createOrder(UUID loggedUserId){
        log.info("Creating order for user: {}", loggedUserId);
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
        BigDecimal totalAmount = cart.getTemporaryTotalAmount();
        User loggedUser = getUserEntity(loggedUserId);
        Event event = getEventEntity(cart.getEventId());
        Order order = new Order(UUID.fromString(cart.getCartId()),event,loggedUser, totalAmount);
        Order savedOrder = orderRepository.save(order);
        List<Long> eventSeatIds = cart.getEventSeatIds();
        List<EventSeat> eventSeats = eventSeatRepository.findAllById(eventSeatIds);
        List<OrderItem> orderItems = new ArrayList<>();
        for(EventSeat eventSeat : eventSeats){
            EventSector eventSector = eventSeat.getEventSector();
            orderItems.add(
                    new OrderItem(order, eventSeat, eventSector.getPrice())
            );
        }
        List<Long> eventSectorIds = cart.getEventSectorIds();
        Map<Long, Integer> eventSectorQuantity = cart.getStandingItems().stream().collect(Collectors.toMap(CartStandingItemRedisModel::getEventSectorId, CartStandingItemRedisModel::getQuantity));
        List<EventSector> eventSectors = eventSectorRepository.findAllById(eventSectorIds);
        for(EventSector eventSector : eventSectors){
            orderItems.add(
                    new OrderItem(order,eventSector, eventSectorQuantity.get(eventSector.getEventSectorId()),eventSector.getPrice())
            );
        }
        orderItemRepository.saveAll(orderItems);
        log.info("Order created successfully with ID: {}, amount: {}", savedOrder.getOrderId(), totalAmount);
        publisher.publishEvent(new OrderCreatedEvent(savedOrder.getOrderId(), loggedUserId, cart.getEventId(), cart.getSeatedItems()));
        return new CreateOrderDTO(savedOrder.getOrderId());
    }
    
    @Transactional
    public void cancelOrder(UUID orderId, UUID loggedUserId) {
        Order order = orderRepository.findByIdWithItemsAndUser(orderId).orElseThrow(() -> new NoSuchElementException("Order does not exist"));
        User user = order.getUser();
        if(!user.getUserId().equals(loggedUserId)){
            log.warn("Invalid logged user ID: {} for orderId: {}", loggedUserId, orderId);
            throw new IllegalAccessError("Invalid logged user ID");
        }
        processOrderCancellation(order);

    }

    @Transactional
    public void expireOrder(UUID orderId){
        Order order = orderRepository.findByIdWithItems(orderId).orElse(null);
        processOrderCancellation(order);
    }

    private void processOrderCancellation(Order order){
        if (order == null || order.getStatus() != OrderStatus.PENDING) {
            return;
        }
        UUID orderId = order.getOrderId();
        Long eventId = order.getEvent().getEventId();
        order.setStatus(OrderStatus.CANCELLED);
        List<OrderItem> orderItems = order.getOrderItems();
        List<Long> eventSeatIds = orderItems.stream().map(OrderItem::getEventSeat).filter(Objects::nonNull).map(EventSeat::getId).toList();
        Map<Long, Integer> eventSectors = orderItems.stream().filter(o -> o.getEventSector() != null).collect(Collectors.toMap(o -> o.getEventSector().getEventSectorId(), OrderItem::getQuantity));
        publisher.publishEvent(new OrderExpiredEvent(orderId, eventId, eventSeatIds, eventSectors));
        publisher.publishEvent(new PaymentCancelledEvent(orderId));
    }

    private User getUserEntity(UUID loggedUserId){
        return userRepository.findById(loggedUserId).orElseThrow(() -> new NoSuchElementException("User with this id doesn't exists."));
    }

    private Event getEventEntity(Long eventId){
        return eventRepository.findById(eventId).orElseThrow(() -> new NoSuchElementException("Event with this id doesn't exists."));
    }

}
