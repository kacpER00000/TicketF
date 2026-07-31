package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.service.EventSeatService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class EventSeatController {
    private final EventSeatService eventSeatService;

    @GetMapping("/event/{eventId}/seats")
    public ResponseEntity<List<EventSeatDTO>> getSeats(@PathVariable Long eventId){
        return ResponseEntity.ok(eventSeatService.getSeatsByEventId(eventId));
    }
}
