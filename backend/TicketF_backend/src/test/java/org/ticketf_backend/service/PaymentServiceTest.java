package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.model.User;
import org.ticketf_backend.rabbitmq.publisher.RefundPublisher;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private StripeClient stripeClient;

    @Mock
    private RefundPublisher refundPublisher;

    @Mock
    private PaymentIntent paymentIntent;

    @Mock
    private Refund refund;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    public void shouldCreatePaymentIntentSuccessfully() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Long eventId = 1L;

        Order order = new Order();
        order.setOrderId(orderId);
        order.setTotalAmount(BigDecimal.valueOf(100.50));
        order.setStatus(OrderStatus.PENDING);
        ReflectionTestUtils.setField(order, "payments", new ArrayList<>());

        Payment savedPayment = new Payment();
        savedPayment.setPaymentId(paymentId);
        savedPayment.setOrder(order);
        savedPayment.setAmount(order.getTotalAmount());
        savedPayment.setStatus(PaymentStatus.PENDING);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        when(stripeClient.v1().paymentIntents().create(any(PaymentIntentCreateParams.class))).thenReturn(paymentIntent);
        when(paymentIntent.getClientSecret()).thenReturn("pi_123_secret_xyz");

        PaymentTokenDTO result = paymentService.createPaymentIntent(orderId, userId, eventId);

        assertNotNull(result);
        assertEquals("pi_123_secret_xyz", result.getClientSecret());
        verify(paymentRepository, times(2)).save(any(Payment.class));
        verify(stripeClient.v1().paymentIntents(), times(1)).create(any(PaymentIntentCreateParams.class));
    }

    @Test
    public void shouldThrowExceptionWhenOrderNotFoundOnPaymentIntentCreate() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> paymentService.createPaymentIntent(orderId, userId, eventId));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    public void shouldThrowExceptionWhenOrderPaidOnPaymentIntentCreate() throws StripeException {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Long eventId = 1L;

        Order order = mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.PAID);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> paymentService.createPaymentIntent(orderId, userId, eventId));
        verify(paymentRepository, never()).save(any(Payment.class));
        verify(stripeClient.v1().paymentIntents(), never()).create(any(PaymentIntentCreateParams.class));
    }

    @Test
    public void shouldChangePaymentStatusSuccessfully() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setStatus(PaymentStatus.PENDING);

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        assertDoesNotThrow(() -> paymentService.changePaymentStatus(paymentId, PaymentStatus.PAID));
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        verify(paymentRepository, times(1)).save(payment);
    }

    @Test
    public void shouldIgnoreStatusChangeWhenPaymentNotPending() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        assertDoesNotThrow(() -> paymentService.changePaymentStatus(paymentId, PaymentStatus.CANCELLED));
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        verify(paymentRepository, never()).save(payment);
    }

    @Test
    public void shouldThrowExceptionWhenPaymentNotFoundOnStatusChange() {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> paymentService.changePaymentStatus(paymentId, PaymentStatus.PAID));
    }

    @Test
    public void shouldProcessRefundSuccessfully() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setUserId(userId);

        Event event = new Event();
        event.setEventStatus(EventStatus.PUBLISHED);
        event.setEndDate(LocalDateTime.now().plusDays(5));

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(user);
        order.setEvent(event);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setPaymentIntentId("pi_123");
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));
        when(stripeClient.v1().refunds().create(any(RefundCreateParams.class))).thenReturn(refund);

        paymentService.processRefund(paymentId, userId);

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        verify(stripeClient.v1().refunds(), times(1)).create(any(RefundCreateParams.class));
        verify(refundPublisher, times(1)).publishRefundPayment(orderId);
        verify(paymentRepository, times(1)).save(payment);
    }

    @Test
    public void shouldProcessRefundWhenEventIsCancelledEvenIfPastEndDate() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setUserId(userId);

        Event event = new Event();
        event.setEventStatus(EventStatus.CANCELLED);
        event.setEndDate(LocalDateTime.now().minusDays(2));

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUser(user);
        order.setEvent(event);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setPaymentIntentId("pi_123");
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));
        when(stripeClient.v1().refunds().create(any(RefundCreateParams.class))).thenReturn(refund);

        paymentService.processRefund(paymentId, userId);

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        verify(refundPublisher, times(1)).publishRefundPayment(orderId);
        verify(paymentRepository, times(1)).save(payment);
    }

    @Test
    public void shouldThrowExceptionWhenPaymentNotFoundOnRefund() {
        UUID paymentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> paymentService.processRefund(paymentId, userId));
        verifyNoInteractions(refundPublisher);
    }

    @Test
    public void shouldThrowAccessDeniedWhenUserDoesNotOwnOrderOnRefund() {
        UUID paymentId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();

        User owner = new User();
        owner.setUserId(ownerId);

        Order order = new Order();
        order.setUser(owner);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setOrder(order);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> paymentService.processRefund(paymentId, otherUserId));
        verifyNoInteractions(refundPublisher);
    }

    @Test
    public void shouldThrowExceptionWhenEventIsArchivedOnRefund() {
        UUID paymentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setUserId(userId);

        Event event = new Event();
        event.setEventStatus(EventStatus.ARCHIVED);
        event.setEndDate(LocalDateTime.now().plusDays(1));

        Order order = new Order();
        order.setUser(user);
        order.setEvent(event);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class, () -> paymentService.processRefund(paymentId, userId));
        verifyNoInteractions(refundPublisher);
    }

    @Test
    public void shouldThrowExceptionWhenEventHasEndedOnRefund() {
        UUID paymentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setUserId(userId);

        Event event = new Event();
        event.setEventStatus(EventStatus.PUBLISHED);
        event.setEndDate(LocalDateTime.now().minusHours(1));

        Order order = new Order();
        order.setUser(user);
        order.setEvent(event);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PAID);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class, () -> paymentService.processRefund(paymentId, userId));
        verifyNoInteractions(refundPublisher);
    }

    @Test
    public void shouldThrowExceptionWhenPaymentIsNotPaidOnRefund() {
        UUID paymentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setUserId(userId);

        Event event = new Event();
        event.setEventStatus(EventStatus.PUBLISHED);
        event.setEndDate(LocalDateTime.now().plusDays(3));

        Order order = new Order();
        order.setUser(user);
        order.setEvent(event);

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.PENDING);

        when(paymentRepository.findByIdWithOrderAndEvent(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class, () -> paymentService.processRefund(paymentId, userId));
        verifyNoInteractions(refundPublisher);
    }

    @Test
    public void shouldFinishRefundSuccessfully() throws StripeException {
        UUID paymentId = UUID.randomUUID();
        String paymentIntentId = "pi_123";

        Payment payment = new Payment();
        payment.setPaymentId(paymentId);
        payment.setPaymentIntentId(paymentIntentId);
        payment.setStatus(PaymentStatus.REFUND_PENDING);

        when(paymentRepository.findByPaymentIntentId(paymentIntentId)).thenReturn(Optional.of(payment));

        paymentService.finishRefund(paymentIntentId);

        assertEquals(PaymentStatus.REFUND, payment.getStatus());
    }

    @Test
    public void shouldThrowExceptionWhenPaymentNotFoundOnFinishRefund() {
        String paymentIntentId = "pi_missing";
        when(paymentRepository.findByPaymentIntentId(paymentIntentId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> paymentService.finishRefund(paymentIntentId));
    }
}
