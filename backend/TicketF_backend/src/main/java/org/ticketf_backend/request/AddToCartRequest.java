package org.ticketf_backend.request;

import lombok.Getter;

import java.util.List;

@Getter
public class AddToCartRequest {
    List<Long> eventSeatsIds;
}
