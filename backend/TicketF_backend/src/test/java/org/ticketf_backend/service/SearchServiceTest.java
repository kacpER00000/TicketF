package org.ticketf_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.ticketf_backend.dto.ArtistSummaryDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.SearchProposedDTO;
import org.ticketf_backend.model.Artist;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.LocationRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class SearchServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private ArtistRepository artistRepository;

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private SearchService searchService;

    private Event event;
    private Artist artist;
    private Location location;
    private Pageable pageable;

    @BeforeEach
    void setUp() {
        event = new Event();
        event.setName("Test Event");
        event.setStartDate(LocalDateTime.now());
        event.setEndDate(LocalDateTime.now().plusDays(1));

        artist = new Artist();
        artist.setFirstName("Test");
        artist.setLastName("Artist");

        City city = new City();
        
        location = new Location();
        location.setName("Test Location");
        location.setCity(city);

        pageable = PageRequest.of(0, 10);
    }

    @Test
    void proposedSearch_ShouldReturnSearchProposedDTO() {
        String query = "test";

        when(eventRepository.findTop3ByNameContainingIgnoreCase(query))
                .thenReturn(List.of(event));
        when(artistRepository.findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query))
                .thenReturn(List.of(artist));
        when(locationRepository.findTop3ByNameContainingIgnoreCase(query))
                .thenReturn(List.of(location));

        SearchProposedDTO result = searchService.proposedSearch(query);

        assertNotNull(result);
        verify(eventRepository).findTop3ByNameContainingIgnoreCase(query);
        verify(artistRepository).findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query);
        verify(locationRepository).findTop3ByNameContainingIgnoreCase(query);
    }

    @Test
    void eventsSearch_ShouldReturnPageOfEventSummaryDTO() {
        String query = "test";
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByNameContainingIgnoreCase(eq(query), any(Pageable.class)))
                .thenReturn(eventPage);

        Page<EventSummaryDTO> result = searchService.eventsSearch(pageable, query);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(eventRepository).findByNameContainingIgnoreCase(eq(query), eq(pageable));
    }

    @Test
    void locationsSearch_ShouldReturnPageOfLocationSummaryDTO() {
        String query = "test";
        Page<Location> locationPage = new PageImpl<>(List.of(location));

        when(locationRepository.findByNameContainingIgnoreCase(eq(query), any(Pageable.class)))
                .thenReturn(locationPage);

        Page<LocationSummaryDTO> result = searchService.locationsSearch(pageable, query);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(locationRepository).findByNameContainingIgnoreCase(eq(query), eq(pageable));
    }

    @Test
    void artistsSearch_ShouldReturnPageOfArtistSummaryDTO() {
        String query = "test";
        Page<Artist> artistPage = new PageImpl<>(List.of(artist));

        when(artistRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(eq(query), eq(query), any(Pageable.class)))
                .thenReturn(artistPage);

        Page<ArtistSummaryDTO> result = searchService.artistsSearch(pageable, query);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(artistRepository).findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(eq(query), eq(query), eq(pageable));
    }
}
