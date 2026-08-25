package org.ticketf_backend.rabbitmq.worker;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;
import org.ticketf_backend.rabbitmq.publisher.EmailEventPublisher;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.service.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketGenerationWorker {
    private final PaymentProcessingFacade paymentProcessingFacade;
    private final OrderRepository orderRepository;
    private final EmailEventPublisher emailEventPublisher;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.PAYMENT_QUEUE)
    public void handlePaymentSuccess(PaymentMessage message) {
        log.info("Received PaymentMessage for orderId: {}, paymentId: {}, stripeEventId: {}",
                message.getOrderId(), message.getPaymentId(), message.getEventStripeId());
        String idempotencyKey = "processed_event:" + message.getEventStripeId();
        Boolean isFirstTime = redisTemplate.opsForValue().setIfAbsent(
                idempotencyKey, "DONE", Duration.ofHours(24)
        );
        if(Boolean.FALSE.equals(isFirstTime)) {
            log.info("Duplicate stripe event skipped: {}", message.getEventStripeId());
            return;
        }
        try{
            Order order = orderRepository.findByIdWithItems(message.getOrderId()).orElseThrow(() -> new NoSuchElementException("Order not found"));
            log.info("Processing payment success for userId: {}", message.getUserId());
            List<Ticket> tickets = paymentProcessingFacade.processPaymentSuccess(
                    message.getPaymentId(),
                    message.getOrderId(),
                    message.getUserId(),
                    message.getEventId()

            );
            log.info("Generated {} tickets for orderId: {}", tickets.size(), message.getOrderId());
            List<OrderItem> orderItems = order.getOrderItems();
            List<EventSeat> eventSeats = orderItems.stream().map(OrderItem::getEventSeat).toList();
            if (!eventSeats.isEmpty()) {
                List<String> keysToDelete = new ArrayList<>();
                for (EventSeat eventSeat : eventSeats) {
                    keysToDelete.add("lock:event:" + eventSeat.getEvent().getEventId() + ":seat:" + eventSeat.getSeat().getSeatId());
                }
                redisTemplate.delete(keysToDelete);
            }
            emailEventPublisher.sendEmailEvent(order.getOrderId());

        } catch (Exception e) {
            log.error("Error processing payment success message for orderId: {}", message.getOrderId(), e);
            redisTemplate.delete(idempotencyKey);
            throw e;
        }
    }
}
