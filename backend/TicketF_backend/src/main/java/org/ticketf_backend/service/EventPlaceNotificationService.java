package org.ticketf_backend.service;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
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

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleSeatLocked(SeatLockedEvent event) {
        String destination = "/topic/event." + event.getEventId();
        SeatStatusDTO payload = new SeatStatusDTO(event.getEventSeatId(), EventSeatStatus.RESERVED);
        messagingTemplate.convertAndSend(destination, payload);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleSeatUnlocked(SeatUnlockedEvent event){
        String destination = "/topic/event." + event.getEventId();
        SeatStatusDTO payload = new SeatStatusDTO(event.getEventSeatId(), EventSeatStatus.FREE);
        messagingTemplate.convertAndSend(destination, payload);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void  handleSectorStandingBooked(SectorStandingBookedEvent event) {
        String destination = "/topic/event." + event.getEventId();
        SectorStatusDTO payload = new SectorStatusDTO(event.getEventSectorId(), event.getQuantity());
        messagingTemplate.convertAndSend(destination, payload);
    }
}