package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventSectorDTO;
import org.ticketf_backend.request.CreateEventConfigurationRequest;
import org.ticketf_backend.request.RemoveEventSeatsRequest;
import org.ticketf_backend.request.SectorUpdateRequest;
import org.ticketf_backend.service.EventSectorService;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventSectorController {
    private final EventSectorService eventSectorService;

    @GetMapping("/{eventId}/seats")
    public ResponseEntity<List<EventSectorDTO>> getSeats(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventSectorService.getSeatsByEventId(eventId));
    }

    @PostMapping("/{eventId}/event-configuration")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSectorDTO>> addEventConfiguration(
            @PathVariable Long eventId,
            @Valid @RequestBody CreateEventConfigurationRequest eventConfigurationRequest,
            @AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                eventSectorService.addConfigurationToEvent(loggedUser.getUserId(), eventId, eventConfigurationRequest.getSectorConfigurations()));
    }

    @PatchMapping("/{eventId}/event-configuration")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<List<EventSectorDTO>> updateEventConfiguration(
            @PathVariable Long eventId,
            @RequestBody List<SectorUpdateRequest> updateRequests,
            @AuthenticationPrincipal CustomUserDetails loggedUser) {
        return ResponseEntity.ok(eventSectorService.updateSectorConfigurations(loggedUser.getUserId(), eventId, updateRequests));
    }

    @DeleteMapping("/{eventId}/seats")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<Void> removeEventSeats(
            @PathVariable Long eventId,
            @Valid @RequestBody RemoveEventSeatsRequest removeEventSeatsRequest,
            @AuthenticationPrincipal CustomUserDetails loggedUser) {
        eventSectorService.removeEventSeats(loggedUser.getUserId(), eventId, removeEventSeatsRequest);
        return ResponseEntity.noContent().build();
    }
}
