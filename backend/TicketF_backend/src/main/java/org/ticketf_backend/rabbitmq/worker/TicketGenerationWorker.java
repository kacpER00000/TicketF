package org.ticketf_backend.rabbitmq.worker;

import lombok.RequiredArgsConstructor;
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
        String idempotencyKey = "processed_event:" + message.getEventStripeId();
        Boolean isFirstTime = redisTemplate.opsForValue().setIfAbsent(
                idempotencyKey, "DONE", Duration.ofHours(24)
        );
        if(Boolean.FALSE.equals(isFirstTime)) {
            return;
        }
        try{
            String cartKey = "cart:"+message.getUserId();
            CartRedisModel cart = (CartRedisModel) redisTemplate.opsForValue().get(cartKey);
            List<Ticket> tickets = paymentProcessingFacade.processPaymentSuccess(
                    message.getPaymentId(), 
                    message.getOrderId(), 
                    message.getUserId(), 
                    cart
            );
            if (cart != null && cart.getReservedSeats() != null) {
                List<EventSeat> eventSeats = eventSeatRepository.findAllById(cart.getReservedSeats());
                List<String> keysToDelete = new ArrayList<>();
                for (EventSeat eventSeat: eventSeats){
                    keysToDelete.add("lock:event:" + cart.getEventId() + ":seat:" + eventSeat.getSeat().getSeatId());
                }
                keysToDelete.add(cartKey);
                redisTemplate.delete(keysToDelete);
            }
            redisTemplate.delete(cartKey);
            
            UserDTO user = userService.getUserById(message.getUserId());
            emailService.sendTicketEmail(user.getEmail(), tickets);
        } catch (Exception e) {
            redisTemplate.delete(idempotencyKey);
            throw e;
        }
    }
}
