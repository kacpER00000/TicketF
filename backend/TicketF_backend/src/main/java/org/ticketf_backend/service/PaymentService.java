package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final StripeClient client;

    private String getClientSecret(Payment payment) throws StripeException {
        String paymentIntentId = payment.getPaymentIntentId();
        if (paymentIntentId == null) {
            return null;
        }
        PaymentIntent paymentIntent = client.v1().paymentIntents().retrieve(paymentIntentId);
        return paymentIntent.getClientSecret();
    }

    public PaymentTokenDTO createPaymentIntent(UUID orderId, UUID userId, Long eventId) throws StripeException {
        log.info("Creating Stripe PaymentIntent for orderId: {}, userId: {}", orderId, userId);
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order does not exist"));
        if(!order.getStatus().equals(OrderStatus.PENDING)) {
            throw new IllegalStateException("Order is either paid or cancelled");
        }
        Optional<Payment> onGoingPayment = paymentRepository.findByOrder_OrderIdAndStatus(orderId, PaymentStatus.PENDING);
        if(onGoingPayment.isPresent() && onGoingPayment.get().getPaymentIntentId() != null && onGoingPayment.get().getStatus().equals(PaymentStatus.PENDING)) {
           return new PaymentTokenDTO(getClientSecret(onGoingPayment.get()));
        }
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        order.addPayment(payment);
        Payment createdPayment = paymentRepository.save(payment);
        log.info("Created PENDING payment record with ID: {}", createdPayment.getPaymentId());

        PaymentIntentCreateParams params =
                PaymentIntentCreateParams.builder()
                        .setAmount(
                                order.getTotalAmount()
                                        .multiply(BigDecimal.valueOf(100))
                                        .setScale(0, RoundingMode.HALF_UP)
                                        .longValue()
                        )
                        .setCurrency("pln")
                        .putMetadata("paymentId", String.valueOf(createdPayment.getPaymentId()))
                        .putMetadata("orderId", String.valueOf(orderId))
                        .putMetadata("userId", String.valueOf(userId))
                        .putMetadata("eventId", String.valueOf(eventId))
                        .build();
        PaymentIntent intent = client.v1().paymentIntents().create(params);
        log.info("Stripe PaymentIntent created successfully with ID: {}", intent.getId());
        createdPayment.setPaymentIntentId(intent.getId());
        paymentRepository.save(createdPayment);
        return new PaymentTokenDTO(intent.getClientSecret());
    }

    @Transactional
    public void changePaymentStatus(UUID paymentId, PaymentStatus status){
        log.info("Changing status of paymentId: {} to {}", paymentId, status);
        Payment payment = paymentRepository.findById(paymentId).orElseThrow(() -> new NoSuchElementException("Payment does not exist"));
        if(!payment.getStatus().equals(PaymentStatus.PENDING)){
            log.info("Payment {} status is already {}, ignoring update to {}", paymentId, payment.getStatus(), status);
            return;
        }
        payment.setStatus(status);
        paymentRepository.save(payment);
        log.info("Payment status updated for paymentId: {} to {}", paymentId, status);
    }
}
