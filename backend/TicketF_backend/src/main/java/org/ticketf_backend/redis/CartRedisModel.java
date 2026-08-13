package org.ticketf_backend.redis;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CartRedisModel {
    @Setter
    private Long eventId;
    private List<Long> reservedSeats;
    @Setter
    private BigDecimal temporaryTotalAmount;
}
