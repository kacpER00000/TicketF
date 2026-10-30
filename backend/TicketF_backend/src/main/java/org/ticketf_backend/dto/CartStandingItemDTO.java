package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class CartStandingItemDTO {
    private Long eventSectorId;
    private String sectorName;
    private BigDecimal price;
    private Integer quantity;
}
