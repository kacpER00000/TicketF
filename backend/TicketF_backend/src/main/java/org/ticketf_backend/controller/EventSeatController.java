package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.request.AddAllSeatsToEvent;
import org.ticketf_backend.request.AddSeatsBySeatNumbersToEvent;
import org.ticketf_backend.request.AddSeatsBySectorAndRowNumberToEvent;
import org.ticketf_backend.request.AddSeatsBySectorToEvent;
import org.ticketf_backend.service.EventSeatService;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventSeatController {
    private final EventSeatService eventSeatService;

    @GetMapping({"/{eventId}/seats"})
    public ResponseEntity<List<EventSeatDTO>> getSeats(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventSeatService.getSeatsByEventId(eventId));
    }

    @PostMapping("/{eventId}/seats/all")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> addAllSeats(
            @PathVariable Long eventId,
            @RequestBody @Valid AddAllSeatsToEvent addSeatsRequest,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.addAllSeats(eventId, addSeatsRequest, loggedUser.getUserId()));
    }

    @PostMapping("/{eventId}/seats")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> addSeatsBySector(
            @PathVariable Long eventId,
            @RequestBody @Valid AddSeatsBySectorToEvent addSeatsRequest,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.addSeatsBySector(eventId, addSeatsRequest, loggedUser.getUserId()));
    }

    @PostMapping("/{eventId}/seats/row")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> addSeatsByRowNumber(
            @PathVariable Long eventId,
            @RequestBody @Valid AddSeatsBySectorAndRowNumberToEvent addSeatsRequest,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.addSeatsByRowNumber(eventId, addSeatsRequest, loggedUser.getUserId()));
    }

    @PostMapping("/{eventId}/seats/seat-numbers")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> addSeatsBySeatNumber(
            @PathVariable Long eventId,
            @RequestBody @Valid AddSeatsBySeatNumbersToEvent addSeatsRequest,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.addSeatsBySeatNumber(eventId, addSeatsRequest, loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}/seats/all")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> deleteAllSeats(
            @PathVariable Long eventId,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.deleteAllSeats(eventId, loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}/seats/sector/{sector}")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> deleteSeatsBySector(
            @PathVariable Long eventId,
            @PathVariable String sector,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.deleteSeatsBySector(eventId, sector, loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}/seats/sector/{sector}/row/{rowNumber}")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> deleteSeatsByRowNumbers(
            @PathVariable Long eventId,
            @PathVariable String sector,
            @PathVariable Integer rowNumber,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.deleteSeatsByRowNumbers(eventId, sector, rowNumber, loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}/seats/sector/{sector}/row/{rowNumber}/seat-numbers")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSeatDTO>> deleteSeatsBySeatNumber(
            @PathVariable Long eventId,
            @PathVariable String sector,
            @PathVariable Integer rowNumber,
            @RequestParam List<Integer> seatNumbers,
            Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(eventSeatService.deleteSeatsBySeatNumber(eventId, sector, rowNumber, seatNumbers, loggedUser.getUserId()));
    }
}
