package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.math.BigDecimal;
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
    private PaymentIntent paymentIntent;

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
}
