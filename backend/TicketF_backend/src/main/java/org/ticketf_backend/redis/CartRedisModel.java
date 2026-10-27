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
    private String cartId;
    private List<CartSeatedItemRedisModel> seatedItems = new ArrayList<>();
    private List<CartStandingItemRedisModel> standingItems = new ArrayList<>();
    private BigDecimal temporaryTotalAmount;

    @JsonIgnore
    public List<Long> getEventSeatIds() {
        if (seatedItems == null) return List.of();
        return seatedItems.stream().map(CartSeatedItemRedisModel::getEventSeatId).toList();
    }

    @JsonIgnore
    public List<Long> getEventSectorIds(){
        if(standingItems == null) return List.of();
        return standingItems.stream().map(CartStandingItemRedisModel::getEventSectorId).toList();
    }
}
