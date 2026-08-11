package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SeatDTO {
    private Long seatId;
    private Long locationId;
    private String sector;
    private Integer rowNumber;
    private Integer seatNumber;
    private String eventName;
    private String locationName;

    public SeatDTO(String sector, Integer rowNumber, Integer seatNumber, String eventName, String locationName) {
        this.sector = sector;
        this.rowNumber = rowNumber;
        this.seatNumber = seatNumber;
        this.eventName = eventName;
        this.locationName = locationName;
    }

    public SeatDTO(Long seatId, Long locationId, String locationName, String sector, Integer rowNumber, Integer seatNumber) {
        this.seatId = seatId;
        this.locationId = locationId;
        this.locationName = locationName;
        this.sector = sector;
        this.rowNumber = rowNumber;
        this.seatNumber = seatNumber;
    }
}
