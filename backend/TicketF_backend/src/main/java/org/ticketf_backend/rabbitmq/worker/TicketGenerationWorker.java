package org.ticketf_backend.rabbitmq.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.model.Ticket;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;
import org.ticketf_backend.repository.EventSeatRepository;
import org.ticketf_backend.service.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketGenerationWorker {
    private final PaymentProcessingFacade paymentProcessingFacade;
    private final EmailService emailService;
    private final UserService userService;
    private final EventSeatRepository eventSeatRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    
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
            String cartKey = "cart:"+message.getUserId();
            CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
            log.info("Processing payment success for userId: {}, cart found: {}", message.getUserId(), cart != null);
            List<Ticket> tickets = paymentProcessingFacade.processPaymentSuccess(
                    message.getPaymentId(), 
                    message.getOrderId(), 
                    message.getUserId(), 
                    cart
            );
            log.info("Generated {} tickets for orderId: {}", tickets.size(), message.getOrderId());
            if (cart != null && cart.getReservedSeats() != null) {
                List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getReservedSeats());
                List<String> keysToDelete = new ArrayList<>();
                for (EventSeat eventSeat: eventSeats){
                    keysToDelete.add("lock:event:" + cart.getEventId() + ":seat:" + eventSeat.getSeat().getSeatId());
                }
                keysToDelete.add(cartKey);
                redisTemplate.delete(keysToDelete);
                log.info("Cleared seat locks and cart in Redis for userId: {}", message.getUserId());
            }
            redisTemplate.delete(cartKey);
            
            UserDTO user = userService.getUserById(message.getUserId());
            emailService.sendTicketEmail(user.getEmail(), tickets);
            log.info("Sent ticket email to: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Error processing payment success message for orderId: {}", message.getOrderId(), e);
            redisTemplate.delete(idempotencyKey);
            throw e;
        }
    }
}
