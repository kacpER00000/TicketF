package org.ticketf_backend.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class UpdateTicketAttendees {
    private List<TicketAttendeesInfo> ticketAttendees;

    public TicketAttendeesInfo getTicketAttendeeInfo(UUID ticketId) {
        return ticketAttendees.stream().filter(t -> t.getTicketId().equals(ticketId)).findFirst().orElse(null);
    }
}
