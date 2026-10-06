package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.CitySummaryDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;
import org.ticketf_backend.service.CityService;
import org.ticketf_backend.service.EventService;

import java.util.List;

@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {
    private final CityService cityService;
    private final EventService eventService;

    @GetMapping
    public ResponseEntity<List<CitySummaryDTO>> getAllCities(){
        return ResponseEntity.ok(cityService.getAllCities());
    }

    @GetMapping("/{cityId}")
    public ResponseEntity<CityDTO> getCity(@PathVariable Long cityId){
        return ResponseEntity.ok(cityService.getCityById(cityId));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<CitySummaryDTO>> getRecommendations(){
        return ResponseEntity.ok(cityService.getTheMostPopularCities());
    }
    @GetMapping("/{cityId}/events")
    public ResponseEntity<Page<EventSummaryDTO>> getCityEvents(
            @PathVariable Long cityId,
            Pageable pageable) {


        return ResponseEntity.ok(eventService.getEventsByCity(pageable,cityId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<CitySummaryDTO> addCity(@RequestBody @Valid AddCityRequest cityRequest){
        return ResponseEntity.ok(cityService.addCity(cityRequest));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<CitySummaryDTO> updateCity(@RequestBody @Valid UpdateCityRequest cityRequest){
        return ResponseEntity.ok(cityService.updateCity(cityRequest));
    }
}
