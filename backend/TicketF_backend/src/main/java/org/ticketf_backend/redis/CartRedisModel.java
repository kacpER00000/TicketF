package org.ticketf_backend.redis;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CartRedisModel {
    private Long eventId;
    private List<CartItemRedisModel> items = new ArrayList<>();
    private BigDecimal temporaryTotalAmount;

    @JsonIgnore
    public List<Long> getEventSeatIds() {
        if (items == null) return List.of();
        return items.stream().map(CartItemRedisModel::getEventSeatId).toList();
    }
}
