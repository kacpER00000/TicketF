package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.status.EventSeatStatus;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class EventSeatDTO {
    private Long eventSeatId;
    private EventSeatStatus status;
    private BigDecimal price;
    private String sector;
    private Integer rowNumber;
    private Integer seatNumber;
}
