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

    private List<Long> eventSeatsIds;
}
