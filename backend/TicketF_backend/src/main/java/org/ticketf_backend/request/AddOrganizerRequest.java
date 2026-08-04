package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddOrganizerRequest {
    @NotBlank
    private String shortName;
    @NotBlank
    private String fullName;
    private String imgId;
    private String imgUrl;
}
