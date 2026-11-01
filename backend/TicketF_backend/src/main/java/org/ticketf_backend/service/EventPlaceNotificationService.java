package org.ticketf_backend.service;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import org.ticketf_backend.dto.SeatStatusDTO;
import org.ticketf_backend.dto.SectorStatusDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.event.SectorStandingBookedEvent;
import org.ticketf_backend.status.EventSeatStatus;

@Service
@RequiredArgsConstructor
public class EventPlaceNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    @EventListener(SeatLockedEvent.class)
    public void handleSeatLocked(SeatLockedEvent event) {
        String destination = "/topic/event." + event.getEventId();
        SeatStatusDTO payload = new SeatStatusDTO(event.getEventSeatId(), EventSeatStatus.RESERVED);
        messagingTemplate.convertAndSend(destination, payload);
    }

    @EventListener(SeatUnlockedEvent.class)
    public void handleSeatUnlocked(SeatUnlockedEvent event){
        String destination = "/topic/event." + event.getEventId();
        SeatStatusDTO payload = new SeatStatusDTO(event.getEventSeatId(), EventSeatStatus.FREE);
        messagingTemplate.convertAndSend(destination, payload);
    }

    @EventListener(SectorStandingBookedEvent.class)
    public void  handleSectorStandingBooked(SectorStandingBookedEvent event) {
        String destination = "/topic/event." + event.getEventId();
        SectorStatusDTO payload = new SectorStatusDTO(event.getEventSectorId(), event.getQuantity());
        messagingTemplate.convertAndSend(destination, payload);
    }
}