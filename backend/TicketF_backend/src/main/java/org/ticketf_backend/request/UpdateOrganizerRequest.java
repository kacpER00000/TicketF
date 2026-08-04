package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateOrganizerRequest {
    private Long organizerId;
    private String newShortName;
    private String newFullName;
    private boolean imageChanged;
    private String imgId;
    private String imgUrl;
}
