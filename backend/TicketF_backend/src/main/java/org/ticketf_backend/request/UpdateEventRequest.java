package org.ticketf_backend.request;

import jakarta.validation.constraints.FutureOrPresent;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateEventRequest {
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
