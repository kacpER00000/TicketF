package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitySummaryDTO {
    private Long cityId;
    private String cityCode;
    private String cityName;
    private String imgUrl;
    private String imgId;
}
