package org.ticketf_backend.request;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@NoArgsConstructor
@Data
public class SectorUpdateRequest {
    private Long eventSectorId;
    private BigDecimal newPrice;
    private Integer newTotalCapacity;
}
