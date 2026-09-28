package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LocationSummaryDTO {
    private Long locationId;
    private String name;
    private String street;
    private CitySummaryDTO city;
    private String imgId;
    private String imgUrl;
}
