package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SeatSummaryDTO {
    private Long seatId;
    private Integer rowNumber;
    private Integer seatNumber;
    private EventSectorSummaryDTO sectorSummary;
}
