package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LocationBasicDTO {
    private Long locationId;
    private String name;
    private String street;
    private String imgId;
    private String imgUrl;
}
