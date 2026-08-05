package org.ticketf_backend.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddLocationRequest {
    @NotNull
    private Long cityId;
    @NotBlank
    private String street;
    @NotBlank
    private String name;
    private String imgId;
    private String imgUrl;
}
