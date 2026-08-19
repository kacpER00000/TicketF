package org.ticketf_backend.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddSeatsBySectorAndRowNumberToEvent {
    private String sector;
    private Integer rowNumber;
    private BigDecimal price;
}
