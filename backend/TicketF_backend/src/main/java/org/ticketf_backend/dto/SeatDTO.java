package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SeatDTO {
    private Long seatId;
    private LocationSummaryDTO locationSummary;
    private String sector;
    private Integer rowNumber;
    private Integer seatNumber;
}
