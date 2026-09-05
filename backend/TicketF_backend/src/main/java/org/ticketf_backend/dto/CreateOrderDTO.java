package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@AllArgsConstructor
public class CreateOrderDTO {
    @Getter
    private UUID orderId;
}
