package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchProposedDTO {
    private List<EventSummaryDTO> events;
    private List<ArtistSummaryDTO> artists;
    private List<LocationSummaryDTO> locations;
}
