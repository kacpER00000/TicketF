package org.ticketf_backend.service;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.model.Order;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.repository.OrderRepository;
import org.ticketf_backend.repository.PaymentRepository;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final StripeClient client;

    public PaymentTokenDTO createPaymentIntent(UUID orderId) throws StripeException {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NoSuchElementException("Order does not exist"));
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setStatus("PENDING");
        order.addPayment(payment);
        paymentRepository.save(payment);
        PaymentIntentCreateParams params =
                PaymentIntentCreateParams.builder().setAmount(order.getTotalAmount().longValue()).setCurrency("pln").build();
        PaymentIntent intent = client.v1().paymentIntents().create(params);
        return new PaymentTokenDTO(intent.getClientSecret());
    }
}
