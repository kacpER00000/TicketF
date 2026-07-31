package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EventSeatDTO {
    private Long id;
    private Long eventId;
    private Long seatId;
    private String status;
    private Float price;
}
