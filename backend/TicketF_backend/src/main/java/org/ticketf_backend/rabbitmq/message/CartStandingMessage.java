package org.ticketf_backend.rabbitmq.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class CartStandingMessage {
    private UUID userId;
    private UUID cartId;
    private Long eventId;
    private Long eventSectorId;
    private Integer quantity;
}
