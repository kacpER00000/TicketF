package org.ticketf_backend.integration;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
import org.ticketf_backend.config.RabbitMQConfig;
import org.ticketf_backend.config.RabbitMQTestConfig;
import org.ticketf_backend.config.RedisTestConfig;
import org.ticketf_backend.model.*;
import org.ticketf_backend.rabbitmq.message.CartStandingMessage;
import org.ticketf_backend.rabbitmq.message.PaymentMessage;
import org.ticketf_backend.rabbitmq.message.SendEmailMessage;
import org.ticketf_backend.rabbitmq.publisher.CartStandingExpirationEventPublisher;
import org.ticketf_backend.rabbitmq.publisher.EmailEventPublisher;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.service.PaymentProcessingFacade;
import org.ticketf_backend.status.OrderStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@Import({RedisTestConfig.class, RabbitMQTestConfig.class})
public class RabbitMQIntegrationTest {

    @Autowired
    private RedisContainer redisContainer;

    @Autowired
    private RabbitMQContainer rabbitMQContainer;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private CartStandingExpirationEventPublisher cartStandingExpirationEventPublisher;

    @MockitoBean
    private PaymentProcessingFacade paymentProcessingFacade;
    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private EventRepository eventRepository;
    @MockitoBean
    private EmailEventPublisher emailEventPublisher;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void shouldProcessPaymentAndGenerateTickets(){
        UUID userId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String stripeEventId = "evt_12345";
        Long eventId = 1L;
        Long seatId = 99L;
        Long cityId=199L;
        Long locationId=299L;

        Order order = mock(Order.class);
        when(order.getOrderId()).thenReturn(orderId);

        EventSeat eventSeat = mock(EventSeat.class);
        Event event = mock(Event.class);
        Seat seat = mock(Seat.class);
        when(event.getEventId()).thenReturn(eventId);
        when(seat.getSeatId()).thenReturn(seatId);
        when(eventSeat.getEvent()).thenReturn(event);
        when(eventSeat.getSeat()).thenReturn(seat);

        OrderItem orderItem = mock(OrderItem.class);
        when(orderItem.getEventSeat()).thenReturn(eventSeat);
        when(order.getOrderItems()).thenReturn(List.of(orderItem));

        City city = mock(City.class);
        when(city.getCityId()).thenReturn(cityId);

        Location location = mock(Location.class);
        when(location.getCity()).thenReturn(city);
        when(location.getLocationId()).thenReturn(locationId);
        when(event.getLocation()).thenReturn(location);

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.of(order));
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        String lockKey = "lock:event:"+eventId+":seat:"+seatId;
        redisTemplate.opsForValue().set(lockKey, userId);

        String orderKey = "order:"+orderId;
        redisTemplate.opsForValue().set(orderKey,orderKey);

        PaymentMessage paymentMessage = new PaymentMessage(userId, eventId, orderId, paymentId, stripeEventId);

        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, paymentMessage);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            verify(paymentProcessingFacade, times(1)).processPaymentSuccess(paymentId, orderId,userId,eventId);

            verify(emailEventPublisher, times(1)).sendEmailEvent(orderId);

            String idempotencyKey = "processed_event:" + stripeEventId;
            assertTrue(redisTemplate.hasKey(idempotencyKey));

        });
    }

    @Test
    void shouldPutMessageInDLQQueueWhenError(){
        UUID userId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String stripeEventId = "evt_12345";
        Long eventId = 1L;

        when(orderRepository.findByIdWithItems(orderId)).thenReturn(Optional.empty());

        PaymentMessage paymentMessage = new PaymentMessage(userId, eventId, orderId, paymentId, stripeEventId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, paymentMessage);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
           Message dlqMessage = rabbitTemplate.receive(RabbitMQConfig.DLQ_PAYMENT_QUEUE);
           assertNotNull(dlqMessage);
            PaymentMessage failedMessage = (PaymentMessage) rabbitTemplate
                    .getMessageConverter()
                    .fromMessage(dlqMessage);
            assertEquals(paymentMessage.getOrderId(), failedMessage.getOrderId());
        });
    }

    @Test
    void shouldProcessSendEmailMessage(){
        UUID orderId = UUID.randomUUID();
        String email = "test@example.com";
        Order order = mock(Order.class);
        User user = mock(User.class);
        when(user.getEmail()).thenReturn(email);
        when(order.getOrderId()).thenReturn(orderId);
        when(order.getUser()).thenReturn(user);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        SendEmailMessage sendEmailMessage = new SendEmailMessage(orderId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EMAIL_EXCHANGE_NAME, RabbitMQConfig.EMAIL_ROUTING_KEY, sendEmailMessage);

        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
           verify(mailSender,times(1)).send(any(SimpleMailMessage.class));
        });
    }

    @Test
    void shouldPutSendEmailMessageInDLQEmailQueueWhenError(){
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        SendEmailMessage sendEmailMessage = new SendEmailMessage(orderId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EMAIL_EXCHANGE_NAME, RabbitMQConfig.EMAIL_ROUTING_KEY, sendEmailMessage);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
           Message dlqMessage = rabbitTemplate.receive(RabbitMQConfig.DLQ_EMAIL_QUEUE);
           assertNotNull(dlqMessage);

           SendEmailMessage failedMessage = (SendEmailMessage) rabbitTemplate
                   .getMessageConverter()
                   .fromMessage(dlqMessage);
           assertEquals(sendEmailMessage.getOrderId(), failedMessage.getOrderId());
        });
    }

    @Test
    void shouldPublishCartStandingMessageToTtlQueue(){
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();

        cartStandingExpirationEventPublisher.sendCartStandingExpireEvent(userId, cartId, 1L, 5L, 3);

        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            Message ttlMessage = rabbitTemplate.receive(RabbitMQConfig.CART_STANDING_TTL_QUEUE);
            assertNotNull(ttlMessage);
            CartStandingMessage received = (CartStandingMessage) rabbitTemplate
                    .getMessageConverter()
                    .fromMessage(ttlMessage);
            assertEquals(userId, received.getUserId());
            assertEquals(cartId, received.getCartId());
            assertEquals(1L, received.getEventId());
            assertEquals(5L, received.getEventSectorId());
            assertEquals(3, received.getQuantity());
        });
    }

    @Test
    void shouldReturnStandingTicketsWhenCartExpires(){
        UUID cartId = UUID.randomUUID();
        Long eventId = 101L;
        Long eventSectorId = 201L;
        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
        stringRedisTemplate.opsForValue().set(availableTicketsKey, "7");

        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.empty());

        CartStandingMessage message = new CartStandingMessage(UUID.randomUUID(), cartId, eventId, eventSectorId, 3);
        rabbitTemplate.convertAndSend(RabbitMQConfig.DLX_CART_STANDING_EXCHANGE_NAME, RabbitMQConfig.DLQ_CART_STANDING_ROUTING_KEY, message);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                assertEquals("10", stringRedisTemplate.opsForValue().get(availableTicketsKey)));
    }

    @Test
    void shouldNotReturnStandingTicketsWhenCartOrderIsPaid(){
        UUID cartId = UUID.randomUUID();
        Long eventId = 102L;
        Long eventSectorId = 202L;
        String availableTicketsKey = "event:" + eventId + ":eventSectorId:" + eventSectorId + ":availableTickets";
        stringRedisTemplate.opsForValue().set(availableTicketsKey, "7");

        Order order = mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.PAID);
        when(orderRepository.findByCartId(cartId)).thenReturn(Optional.of(order));

        CartStandingMessage message = new CartStandingMessage(UUID.randomUUID(), cartId, eventId, eventSectorId, 3);
        rabbitTemplate.convertAndSend(RabbitMQConfig.DLX_CART_STANDING_EXCHANGE_NAME, RabbitMQConfig.DLQ_CART_STANDING_ROUTING_KEY, message);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                verify(orderRepository, times(1)).findByCartId(cartId));
        assertEquals("7", stringRedisTemplate.opsForValue().get(availableTicketsKey));
    }
}
