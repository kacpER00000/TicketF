package org.ticketf_backend.redis;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CartRedisModel {
    @Setter
    private UUID userId;
    private List<SeatRedisModel> reservedSeats;
    @Setter
    private Float temporaryTotalAmount;
}
