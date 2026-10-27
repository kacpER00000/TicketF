package org.ticketf_backend.request;

import lombok.Data;

@Data
public class AddToCartStanding {
    private Long eventSectorId;
    private Integer quantity;
}
