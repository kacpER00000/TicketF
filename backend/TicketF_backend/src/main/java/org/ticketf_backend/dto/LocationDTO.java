package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LocationDTO {
    private Long locationId;
    private String name;
    private String street;
    private CitySummaryDTO city;
    private String imgId;
    private String imgUrl;
    private String description;
    private List<ArtistSummaryDTO> artistsPerformed;
}
