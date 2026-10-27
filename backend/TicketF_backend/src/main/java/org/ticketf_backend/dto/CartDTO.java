package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CartDTO {
    private EventSummaryDTO event;
    private List<SeatSummaryDTO> seats;
    private List<CartStandingItemDTO> standings;
    private BigDecimal totalAmount;
}
