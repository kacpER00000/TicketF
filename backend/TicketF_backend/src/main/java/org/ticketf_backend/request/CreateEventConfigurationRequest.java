package org.ticketf_backend.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class CreateEventConfigurationRequest {
    @NotEmpty(message = "Sector configurations cannot be empty")
    @Valid
    private List<@Valid SectorConfigurationRequest> sectorConfigurations;
}
