package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ArtistDTO {
    private Long artistId;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String birthplace;
    private String description;
    private String imgId;
    private String imgUrl;
    private List<EventSummaryDTO> events;
}
