package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderDTO {
    private UUID orderId;
    private String status;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;
    private UserSummaryDTO userSummary;
    private List<SeatSummaryDTO> seats;
}
