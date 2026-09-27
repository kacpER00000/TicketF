package org.ticketf_backend.rabbitmq.worker;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;
import org.ticketf_backend.rabbitmq.publisher.EmailEventPublisher;
import org.ticketf_backend.redis.CartItemRedisModel;
import org.ticketf_backend.redis.CartRedisModel;
import org.ticketf_backend.repository.EventRepository;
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
    private final EventRepository eventRepository;
    private final EmailEventPublisher emailEventPublisher;
    private final StringRedisTemplate redisTemplate;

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
            Event event = eventRepository.findById(message.getEventId()).orElseThrow(() -> new NoSuchElementException("Event not found"));
            Long cityId = event.getLocation().getCity().getCityId();
            List<Artist> artistsParticipating = event.getEventArtists().stream().map(EventArtist::getArtist).toList();
            log.info("Processing payment success for userId: {}", message.getUserId());
            paymentProcessingFacade.processPaymentSuccess(
                    message.getPaymentId(),
                    message.getOrderId(),
                    message.getUserId(),
                    message.getEventId()

            );
            emailEventPublisher.sendEmailEvent(order.getOrderId());
            redisTemplate.opsForZSet().incrementScore("ranking:cities", String.valueOf(cityId), 1.0);
            redisTemplate.opsForZSet().incrementScore("ranking:events", String.valueOf(message.getEventId()), 1.0);
            redisTemplate.opsForZSet().incrementScore("ranking:city:" + cityId + ":events", String.valueOf(message.getEventId()),1.0);
            for (Artist artist : artistsParticipating) {
                String artistId = String.valueOf(artist.getArtistId());
                redisTemplate.opsForZSet().incrementScore("ranking:artists", artistId, 1.0);
            }
        } catch (Exception e) {
            log.error("Error processing payment success message for orderId: {}", message.getOrderId(), e);
            redisTemplate.delete(idempotencyKey);
            throw e;
        }
    }
}
