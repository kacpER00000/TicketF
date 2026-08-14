package org.ticketf_backend.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddAllSeatsToEvent {
    private Long eventId;
    private BigDecimal price;
}
