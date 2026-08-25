package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddSeatsBySectorAndRowNumberToEvent {
    @NotBlank(message = "Sector cannot be blank")
    private String sector;

    @NotNull(message = "Row number cannot be null")
    @Positive(message = "Row number must be positive")
    private Integer rowNumber;

    @NotNull(message = "Price cannot be null")
    @Positive(message = "Price must be greater than zero")
    private BigDecimal price;
}
