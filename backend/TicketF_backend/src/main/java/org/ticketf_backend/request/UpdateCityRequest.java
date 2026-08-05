package org.ticketf_backend.request;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateCityRequest {
    private Long cityId;
    private String cityCode;
    private String cityName;
}
