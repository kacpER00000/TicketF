package org.ticketf_backend.request;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class PaymentIntentRequest {
    private UUID orderId;
    private Long eventId;
}
