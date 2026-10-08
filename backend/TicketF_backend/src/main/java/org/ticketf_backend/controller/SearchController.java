package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.ticketf_backend.dto.ArtistSummaryDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.SearchProposedDTO;
import org.ticketf_backend.service.SearchService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SearchController {
    private final SearchService searchService;

    @GetMapping("/proposed-search")
    public ResponseEntity<SearchProposedDTO> proposedSearch(@RequestParam String query){
        return ResponseEntity.ok(searchService.proposedSearch(query));
    }

    @GetMapping("/events/search")
    public ResponseEntity<Page<EventSummaryDTO>> eventsSearch(@RequestParam String query, Pageable pageable){
        return ResponseEntity.ok(searchService.eventsSearch(pageable, query));
    }

    @GetMapping("/artists/search")
    public ResponseEntity<Page<ArtistSummaryDTO>> artistsSearch(@RequestParam String query, Pageable pageable){
        return ResponseEntity.ok(searchService.artistsSearch(pageable, query));
    }

    @GetMapping("/locations/search")
    public ResponseEntity<Page<LocationSummaryDTO>> locationsSearch(@RequestParam String query, Pageable pageable){
        return ResponseEntity.ok(searchService.locationsSearch(pageable, query));
    }
}
