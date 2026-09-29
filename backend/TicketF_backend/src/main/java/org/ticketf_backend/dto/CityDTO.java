package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CityDTO {
    private Long cityId;
    private String cityCode;
    private String cityName;
    private String imgUrl;
    private String imgId;
    private String description;
    private List<LocationSummaryDTO> locations;
    private List<EventSummaryDTO> trendingEvents;
    private List<EventSummaryDTO> allEvents;
}
