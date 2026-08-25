package org.ticketf_backend.rabbitmq.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class PaymentMessage {
    private UUID userId;
    private Long eventId;
    private UUID orderId;
    private UUID paymentId;
    private String eventStripeId;
}
