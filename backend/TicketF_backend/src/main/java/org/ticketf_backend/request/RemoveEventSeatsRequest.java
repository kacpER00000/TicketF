package org.ticketf_backend.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class RemoveEventSeatsRequest {
    @NotNull(message = "Event sector ID cannot be null")
    private Long eventSectorId;

    @NotEmpty(message = "Seat IDs to remove cannot be empty")
    private List<Long> seatIdsToRemove;
}
