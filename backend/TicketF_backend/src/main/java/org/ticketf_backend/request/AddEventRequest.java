package org.ticketf_backend.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AddEventRequest {
    @NotBlank
    private String name;
    @FutureOrPresent
    private LocalDateTime startDate;
    @FutureOrPresent
    private LocalDateTime endDate;
    @NotNull
    private Long locationId;
    @NotNull
    private Long organizerId;
    @NotBlank
    private String description;
    private String imgId;
    private String imgUrl;
}
