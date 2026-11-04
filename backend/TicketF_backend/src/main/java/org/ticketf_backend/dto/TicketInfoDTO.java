package org.ticketf_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.status.TicketStatus;

import java.time.LocalDate;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class TicketInfoDTO {
    private UUID ticketId;
    private OrderSummaryDTO orderSummary;
    private String attendeeFirstName;
    private String attendeeLastName;
    private LocalDate attendeeBirthdate;
    private EventSectorSummaryDTO eventSectorSummary;
    private SeatSummaryDTO eventSeatSummary;
    private TicketStatus ticketStatus;
    private boolean isPersonalized;
}
