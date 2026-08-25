package org.ticketf_backend.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateEventRequest {
    @NotNull(message = "Event ID cannot be null")
    private Long eventId;
    private String name;
    @FutureOrPresent
    private LocalDateTime startDate;
    @FutureOrPresent
    private LocalDateTime endDate;
    private Long locationId;
    private Long organizerId;
    private String description;
    private boolean isImageChanged;
    private String imgId;
    private String imgUrl;
}
