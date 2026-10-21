package org.ticketf_backend.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.util.List;

@NoArgsConstructor
@Data
public class SectorConfigurationRequest {
    @NotNull(message = "Sector ID cannot be null")
    private Long sectorId;

    @NotNull(message = "Event type cannot be null")
    private SectorType sectorType;

    /** Required for SEATED sectors, ignored for STANDING sectors. */
    private List<Long> seatsIds;

    @NotNull(message = "Price cannot be null")
    @Positive(message = "Price must be greater than zero")
    private BigDecimal price;

    /** Required for STANDING sectors, ignored for SEATED sectors (derived from seats). */
    @Positive(message = "Total capacity must be greater than zero")
    private Integer totalCapacity;
}
