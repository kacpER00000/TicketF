package org.ticketf_backend.redis;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SeatRedisModel {
    private Long eventSeatId;
    private Long seatId;
    private Long eventId;
    private String eventName;
    private String locationName;
    private String sector;
    private Integer rowNumber;
    private Integer seatNumber;
    private Float price;
}
