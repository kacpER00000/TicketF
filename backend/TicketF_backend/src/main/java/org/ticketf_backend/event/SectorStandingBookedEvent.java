package org.ticketf_backend.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SectorStandingBookedEvent {
    private Long eventId;
    private Long eventSectorId;
    private Integer quantity;
}
