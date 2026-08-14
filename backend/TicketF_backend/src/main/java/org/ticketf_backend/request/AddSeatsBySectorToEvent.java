package org.ticketf_backend.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddSeatsBySectorToEvent {
    private Long eventId;
    private String sector;
    private BigDecimal price;
}
