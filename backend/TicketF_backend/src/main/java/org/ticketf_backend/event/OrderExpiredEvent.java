package org.ticketf_backend.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.EventSector;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderExpiredEvent {
    private UUID orderId;
    private Long eventId;
    private List<Long> eventSeatIds;
    private Map<Long, Integer> eventSectors;
}
