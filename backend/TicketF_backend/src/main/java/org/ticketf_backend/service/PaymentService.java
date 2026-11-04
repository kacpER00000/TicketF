package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.rabbitmq.publisher.RefundPublisher;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;
import org.ticketf_backend.status.EventStatus;
import org.ticketf_backend.status.OrderStatus;
import org.ticketf_backend.status.PaymentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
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
    private final RefundPublisher refundPublisher;

    private PaymentIntent retrievePaymentIntent(String paymentIntentId) throws StripeException {
        if (paymentIntentId == null) {
            return null;
        }
        return client.v1().paymentIntents().retrieve(paymentIntentId);
    }

    private String getClientSecret(Payment payment) throws StripeException {
        PaymentIntent paymentIntent = retrievePaymentIntent(payment.getPaymentIntentId());
        return paymentIntent != null ? paymentIntent.getClientSecret() : null;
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

    public void processRefund(UUID paymentId, UUID loggedUserId) throws StripeException {
        log.info("Refunding paymentId: {}", paymentId);
        Payment payment = paymentRepository.findByIdWithOrderAndEvent(paymentId).orElseThrow(() -> new NoSuchElementException("Payment does not exist"));
        Order order = payment.getOrder();
        if(!order.getUser().getUserId().equals(loggedUserId)){
            throw new AccessDeniedException("You are not authorized to perform this operation");
        }

        Event event = order.getEvent();

        if (event.getEventStatus().equals(EventStatus.ARCHIVED) ||
            (!event.getEventStatus().equals(EventStatus.CANCELLED) && event.getEndDate().isBefore(LocalDateTime.now()))) {
            throw new IllegalStateException("Cannot refund payment for an event that has already ended");
        }

        if(!payment.getStatus().equals(PaymentStatus.PAID)){
            log.info("Payment {} status is not {}, so no refund can be done.", paymentId, payment.getStatus());
            throw new IllegalStateException("Cannot refund a payment that is not PAID");
        }

        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(payment.getPaymentIntentId())
                .putMetadata("paymentId", String.valueOf(payment.getPaymentId()))
                .build();
        Refund refund = client.v1().refunds().create(params);
        payment.setStatus(PaymentStatus.REFUND_PENDING);
        refundPublisher.publishRefundPayment(order.getOrderId());
        paymentRepository.save(payment);
    }

    @Transactional
    public void finishRefund(String paymentIntentId) throws StripeException {
        Payment payment = paymentRepository.findByPaymentIntentId(paymentIntentId).orElseThrow(() -> new NoSuchElementException("Payment does not exist"));
        log.info("Finishing refund paymentId: {}", payment.getPaymentId());
        payment.setStatus(PaymentStatus.REFUND);
    }


}
