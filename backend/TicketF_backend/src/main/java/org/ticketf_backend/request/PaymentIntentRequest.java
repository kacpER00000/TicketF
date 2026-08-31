package org.ticketf_backend.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class PaymentIntentRequest {
    @NotNull(message = "Order ID cannot be null")
    private UUID orderId;
    private Long eventId;
}
