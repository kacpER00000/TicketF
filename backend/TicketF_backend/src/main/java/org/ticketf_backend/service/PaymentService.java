package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final StripeClient client;

    @Transactional
    public PaymentTokenDTO createPaymentIntent(UUID orderId, UUID userId) throws StripeException {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order does not exist"));
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setStatus("PENDING");
        order.addPayment(payment);
        Payment createdPayment = paymentRepository.save(payment);
        PaymentIntentCreateParams params =
                PaymentIntentCreateParams.builder()
                        .setAmount(
                                order.getTotalAmount()
                                        .multiply(BigDecimal.valueOf(100))
                                        .longValueExact()
                        )
                        .setCurrency("pln")
                        .putMetadata("paymentId", String.valueOf(createdPayment.getPaymentId()))
                        .putMetadata("orderId", String.valueOf(orderId))
                        .putMetadata("userId", String.valueOf(userId))
                        .build();
        PaymentIntent intent = client.v1().paymentIntents().create(params);
        return new PaymentTokenDTO(intent.getClientSecret());
    }

    @Transactional
    public void changePaymentStatus(UUID paymentId, String status){
        Payment payment = paymentRepository.findById(paymentId).orElseThrow(() -> new NoSuchElementException("Payment does not exist"));
        if(!payment.getStatus().equals("PENDING")){
            return;
        }
        payment.setStatus(status);
        paymentRepository.save(payment);
    }
}
