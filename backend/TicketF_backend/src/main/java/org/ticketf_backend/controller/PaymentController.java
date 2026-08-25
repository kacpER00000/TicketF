package org.ticketf_backend.controller;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.rabbitmq.publisher.PaymentEventPublisher;
import org.ticketf_backend.request.PaymentIntentRequest;
import org.ticketf_backend.service.PaymentService;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    @Value("${stripe.api.webhook_signing_key}")
    private String webhookSecret;
    private final PaymentService paymentService;
    private final PaymentEventPublisher paymentEventPublisher;

    @PostMapping
    public ResponseEntity<PaymentTokenDTO> createPaymentIntent(@RequestBody PaymentIntentRequest paymentIntentRequest, @AuthenticationPrincipal CustomUserDetails loggedUser) throws StripeException {
        log.info("Creating PaymentIntent for orderId: {}, userId: {}", paymentIntentRequest.getOrderId(), loggedUser.getUserId());
        return ResponseEntity.ok(paymentService.createPaymentIntent(paymentIntentRequest.getOrderId(), loggedUser.getUserId(), paymentIntentRequest.getEventId()));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleStripeEvent(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {

        try {
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
            String paymentIntentType = event.getType();
            log.info("Received Stripe webhook event: {}", paymentIntentType);
            if (event.getDataObjectDeserializer().getObject().isPresent() &&
                    event.getDataObjectDeserializer().getObject().get() instanceof PaymentIntent) {
                PaymentIntent intent = (PaymentIntent) event.getDataObjectDeserializer().getObject().orElse(null);
                if(intent == null) {
                    log.error("Stripe event deserialized PaymentIntent object is null");
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                }
                String paymentIdString = intent.getMetadata().get("paymentId");
                UUID paymentId = UUID.fromString(paymentIdString);
                String orderIdString = intent.getMetadata().get("orderId");
                UUID orderId = UUID.fromString(orderIdString);
                String userIdString = intent.getMetadata().get("userId");
                UUID userId = UUID.fromString(userIdString);
                String eventIdString = intent.getMetadata().get("eventId");
                Long eventId = Long.parseLong(eventIdString);
                String stripeEventId = intent.getId();
                if("payment_intent.succeeded".equals(paymentIntentType)) {
                    log.info("Payment succeeded for paymentId: {}, orderId: {}. Publishing RabbitMQ event.", paymentId, orderId);
                    paymentEventPublisher.sendPaymentEvent(orderId,paymentId,stripeEventId,userId,eventId);
                } else if("payment_intent.cancelled".equals(paymentIntentType)) {
                    log.info("Payment cancelled for paymentId: {}", paymentId);
                    paymentService.changePaymentStatus(paymentId, "CANCELED");
                }
            }
            return ResponseEntity.ok().build();

        } catch (SignatureVerificationException e) {
            log.error("Invalid Webhook signature", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid signature");
        } catch (Exception e) {
            log.error("Error processing Stripe webhook event", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
