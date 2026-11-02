package org.ticketf_backend.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class TicketAttendeesInfo {
    private UUID ticketId;
    private String attendeeFirstName;
    private String attendeeLastName;
    private LocalDate attendeeBirthdate;
}
