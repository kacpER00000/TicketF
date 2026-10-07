package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.EventDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.EventService;
import org.ticketf_backend.service.LocationService;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;
    private final CloudinaryService cloudinaryService;
    private final EventService eventService;

    @GetMapping
    public ResponseEntity<Page<LocationSummaryDTO>> getAllLocations(Pageable pageable) {
        return ResponseEntity.ok(locationService.getAllLocations(pageable));
    }

    @GetMapping("/{locationId}")
    public ResponseEntity<LocationDTO> getLocation(@PathVariable Long locationId) {
        return ResponseEntity.ok(locationService.getLocationById(locationId));
    }

    @GetMapping("/{locationId}/events")
    public ResponseEntity<Page<EventSummaryDTO>> getEventsByLocation(@PathVariable Long locationId, Pageable pageable) {
        return ResponseEntity.ok(eventService.getEventsByLocation(pageable, locationId));
    }

    @GetMapping("/city/{cityId}")
    public ResponseEntity<List<LocationSummaryDTO>> getLocationsByCity(@PathVariable Long cityId) {
        return ResponseEntity.ok(locationService.getLocationsByCityId(cityId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<LocationSummaryDTO> addLocation(@RequestBody @Valid AddLocationRequest locationRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.addLocation(locationRequest));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<LocationSummaryDTO> updateLocation(@RequestBody @Valid UpdateLocationRequest locationRequest) {
        if (Boolean.TRUE.equals(locationRequest.getImageChanged())) {
            LocationDTO location = locationService.getLocationById(locationRequest.getLocationId());
            String imgId = location.getImgId();
            if (imgId != null) {
                cloudinaryService.deleteImage(imgId);
            }
        }
        return ResponseEntity.ok(locationService.updateLocation(locationRequest));
    }
}
