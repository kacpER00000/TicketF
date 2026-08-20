package org.ticketf_backend.redis;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CartRedisModel {
    private Long eventId;
    private List<CartItemRedisModel> items = new ArrayList<>();
    private BigDecimal temporaryTotalAmount;

    public List<Long> getEventSeatIds() {
        if (items == null) return List.of();
        return items.stream().map(CartItemRedisModel::getEventSeatId).toList();
    }
}
