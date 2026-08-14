package org.ticketf_backend.request;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class AddSeatsBySeatNumbersToEvent {
    private Long eventId;
    private String sector;
    private Integer rowNumber;
    private List<Integer> seatNumbers;
    private BigDecimal price;
}
