package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddSeatsRequest {
    @NotNull
    private Long locationId;
    @NotBlank
    private String sector;
    @NotNull
    private Integer rowNumber;
    @NotEmpty
    private List<Integer> seatNumbers;
}
