package org.ticketf_backend.redis;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRedisModel {
    private Long eventSeatId;
    private Long seatId;
}
