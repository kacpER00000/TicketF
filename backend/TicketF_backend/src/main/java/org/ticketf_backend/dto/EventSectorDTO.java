package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class EventSectorDTO {
    private Long sectorId;
    private String sectorName;
    private BigDecimal price;
    private SectorType sectorType;
    private Integer totalCapacity;
    private Integer availableTickets;
    private List<EventSeatDTO> seats;
}
