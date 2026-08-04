package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrganizerDTO {
    private Long organizerId;
    private String shortName;
    private String fullName;
    private String imgId;
    private String imgUrl;
}
