package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class SeatSummaryDTO {
    private Long seatId;
    private String sector;
    private Integer rowNumber;
    private Integer seatNumber;
    private BigDecimal price;
}
