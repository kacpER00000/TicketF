package org.ticketf_backend.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateArtistRequest {
    private Long artistId;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String birthplace;
    private String description;
    private Boolean imageChanged;
    private String imgId;
    private String imgUrl;
}
