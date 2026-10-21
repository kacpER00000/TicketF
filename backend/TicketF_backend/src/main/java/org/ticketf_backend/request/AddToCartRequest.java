package org.ticketf_backend.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AddToCartRequest {
    @NotNull(message = "Event ID cannot be null")
    private Long eventId;

    private List<AddToCartStanding> standings;

    @NotEmpty(message = "Event seat IDs cannot be null or empty")
    private List<Long> eventSeatsIds;
}
