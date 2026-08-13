package org.ticketf_backend.request;

import lombok.Data;
import lombok.Getter;

import java.util.List;

@Data
public class AddToCartRequest {
    Long eventId;
    List<Long> eventSeatsIds;
}
