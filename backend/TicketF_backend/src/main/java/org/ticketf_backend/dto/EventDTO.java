package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.status.EventStatus;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EventDTO {
    private Long eventId;
    private String name;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String imgId;
    private String imgUrl;
    private LocationSummaryDTO locationSummary;
    private OrganizerSummaryDTO organizerSummary;
    private EventStatus eventStatus;
    private String description;
    private List<ArtistSummaryDTO> artists;
}
