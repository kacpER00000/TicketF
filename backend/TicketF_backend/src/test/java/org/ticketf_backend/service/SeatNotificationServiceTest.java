package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.ticketf_backend.dto.SeatStatusDTO;
import org.ticketf_backend.event.SeatLockedEvent;
import org.ticketf_backend.event.SeatUnlockedEvent;
import org.ticketf_backend.status.EventSeatStatus;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class SeatNotificationServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private SeatNotificationService seatNotificationService;

    @Test
    public void shouldHandleSeatLockedEvent() {
        Long eventId = 1L;
        Long seatId = 10L;
        SeatLockedEvent event = new SeatLockedEvent(eventId, seatId);

        seatNotificationService.handleSeatLocked(event);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/event.1"),
                eq(new SeatStatusDTO(seatId, EventSeatStatus.RESERVED))
        );
    }

    @Test
    public void shouldHandleSeatUnlockedEvent() {
        Long eventId = 1L;
        Long seatId = 10L;
        SeatUnlockedEvent event = new SeatUnlockedEvent(eventId, seatId);

        seatNotificationService.handleSeatUnlocked(event);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/event.1"),
                eq(new SeatStatusDTO(seatId, EventSeatStatus.FREE))
        );
    }
}
