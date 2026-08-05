package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AddCityRequest {
    @NotBlank
    private String cityCode;
    @NotBlank
    private String cityName;
}

