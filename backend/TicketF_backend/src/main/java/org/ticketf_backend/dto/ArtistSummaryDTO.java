package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;

@Data
@AllArgsConstructor
public class ArtistSummaryDTO {
    private Long artistId;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String birthplace;
    private String description;
    private String imgId;
    private String imgUrl;
}
