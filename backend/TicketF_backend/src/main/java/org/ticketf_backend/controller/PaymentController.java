package org.ticketf_backend.controller;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.request.PaymentIntentRequest;
import org.ticketf_backend.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    @Value("${stripe.api.webhook_signing_key}")
    private String webhookSecret;
    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentTokenDTO> createPaymentIntent(@RequestBody PaymentIntentRequest paymentIntentRequest) throws StripeException {
        return ResponseEntity.ok(paymentService.createPaymentIntent(paymentIntentRequest.getOrderId()));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleStripeEvent(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {

        try {
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
            if ("payment_intent.succeeded".equals(event.getType())) {
                System.out.println("Succeeded");
            }
            return ResponseEntity.ok().build();

        } catch (SignatureVerificationException e) {
            System.err.println("Invalid Webhook signature");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid signature");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
