package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventDTO;
import org.ticketf_backend.request.AddEventRequest;
import org.ticketf_backend.request.UpdateEventRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.EventService;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public ResponseEntity<Page<EventDTO>> getLatestEvents(Pageable pageable) {
        return ResponseEntity.ok(eventService.getLatestEvents(pageable));
    }

    @GetMapping("/trending")
    public ResponseEntity<List<EventDTO>> getTrendingEvents() {
        return ResponseEntity.ok(eventService.getTrendingEvents());
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventDTO> getEventById(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.getEventById(eventId));
    }

    @GetMapping("/locations/{locationId}")
    public ResponseEntity<Page<EventDTO>> getLatestEventsByLocation(@PathVariable Long locationId, Pageable pageable) {
        return ResponseEntity.ok(eventService.getLatestEventsByLocation(locationId, pageable));
    }

    @GetMapping("/organizers/{organizerId}")
    public ResponseEntity<Page<EventDTO>> getLatestEventsByOrganizer(@PathVariable Long organizerId, Pageable pageable) {
        return ResponseEntity.ok(eventService.getLatestEventsByOrganizer(organizerId, pageable));
    }

    @GetMapping("/organizers/{organizerId}/all")
    public ResponseEntity<Page<EventDTO>> getAllEventsByOrganizer(@PathVariable Long organizerId, Pageable pageable) {
        return ResponseEntity.ok(eventService.getAllEventsByOrganizer(organizerId, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<EventDTO> addEvent(@RequestBody @Valid AddEventRequest addEventRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.addEvent(addEventRequest));
    }

    @PostMapping("/{eventId}/draft")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<Void> draftEvent(@PathVariable Long eventId, @AuthenticationPrincipal CustomUserDetails loggedUser){
        eventService.draftEvent(eventId, loggedUser.getUserId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{eventId}/publish")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<Void> publishEvent(@PathVariable Long eventId, @AuthenticationPrincipal CustomUserDetails loggedUser){
        eventService.publishEvent(eventId, loggedUser.getUserId());
        return ResponseEntity.ok().build();
    }
    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<EventDTO> updateEvent(@RequestBody @Valid UpdateEventRequest updateEventRequest, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        if (updateEventRequest.isImageChanged()) {
            EventDTO event = eventService.getEventById(updateEventRequest.getEventId());
            String imgId = event.getImgId();
            if (imgId != null) {
                cloudinaryService.deleteImage(imgId);
            }
        }
        return ResponseEntity.ok(eventService.updateEvent(updateEventRequest, loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<Void> cancelEvent(@PathVariable Long eventId, @AuthenticationPrincipal CustomUserDetails loggedUser) {
        eventService.cancelEvent(eventId, loggedUser.getUserId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{eventId}/artists/{artistId}")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<EventDTO> addArtistToEvent(@PathVariable Long eventId, @PathVariable Long artistId,@AuthenticationPrincipal CustomUserDetails loggedUser){
        return ResponseEntity.ok(eventService.addArtistToEvent(eventId,artistId,loggedUser.getUserId()));
    }

    @DeleteMapping("/{eventId}/artists/{artistId}")
    @PreAuthorize("hasAuthority('ROLE_ORGANIZER')")
    public ResponseEntity<EventDTO> removeArtistFromEvent(@PathVariable Long eventId, @PathVariable Long artistId,@AuthenticationPrincipal CustomUserDetails loggedUser){
        return ResponseEntity.ok(eventService.deleteArtistFromEvent(eventId,artistId,loggedUser.getUserId()));
    }
}
