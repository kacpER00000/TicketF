package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.LocationService;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public ResponseEntity<List<LocationDTO>> getAllLocations() {
        return ResponseEntity.ok(locationService.getAllLocations());
    }

    @GetMapping("/{locationId}")
    public ResponseEntity<LocationDTO> getLocation(@PathVariable Long locationId) {
        return ResponseEntity.ok(locationService.getLocationById(locationId));
    }

    @GetMapping("/city/{cityId}")
    public ResponseEntity<List<LocationDTO>> getLocationsByCity(@PathVariable Long cityId) {
        return ResponseEntity.ok(locationService.getLocationsByCityId(cityId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<LocationDTO> addLocation(@RequestBody @Valid AddLocationRequest locationRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.addLocation(locationRequest));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<LocationDTO> updateLocation(@RequestBody @Valid UpdateLocationRequest locationRequest) {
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
