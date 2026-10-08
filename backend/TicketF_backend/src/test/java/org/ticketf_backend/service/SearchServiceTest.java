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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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

        SearchProposedDTO result = searchService.proposedSearch(query, null, null);

        assertNotNull(result);
        verify(eventRepository).findTop3ByNameContainingIgnoreCase(query);
        verify(artistRepository).findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query);
        verify(locationRepository).findTop3ByNameContainingIgnoreCase(query);
    }

    @Test
    void proposedSearch_WithDates_ShouldFilterEventsByDates() {
        String query = "test";
        LocalDateTime start = LocalDateTime.of(LocalDate.now(), LocalTime.MIDNIGHT);
        LocalDateTime end = LocalDateTime.of(start.plusDays(5).toLocalDate(), LocalTime.of(23,59));

        when(eventRepository.findTop3ByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(query, start, end))
                .thenReturn(List.of(event));
        when(artistRepository.findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query))
                .thenReturn(List.of(artist));
        when(locationRepository.findTop3ByNameContainingIgnoreCase(query))
                .thenReturn(List.of(location));

        SearchProposedDTO result = searchService.proposedSearch(query, start.toLocalDate(), end.toLocalDate());

        assertNotNull(result);
        verify(eventRepository).findTop3ByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(query, start, end);
        verify(eventRepository, never()).findTop3ByNameContainingIgnoreCase(anyString());
        verify(artistRepository).findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query);
        verify(locationRepository).findTop3ByNameContainingIgnoreCase(query);
    }

    @Test
    void eventsSearch_ShouldReturnPageOfEventSummaryDTO() {
        String query = "test";
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByNameContainingIgnoreCase(eq(query), any(Pageable.class)))
                .thenReturn(eventPage);

        Page<EventSummaryDTO> result = searchService.eventsSearch(pageable, query, null, null);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(eventRepository).findByNameContainingIgnoreCase(eq(query), eq(pageable));
    }

    @Test
    void eventsSearch_WithOnlyStartDate_ShouldUseDefaultEndDate() {
        String query = "test";
        LocalDateTime start = LocalDateTime.of(LocalDate.now(), LocalTime.MIDNIGHT);
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
                eq(query), eq(start), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(eventPage);

        Page<EventSummaryDTO> result = searchService.eventsSearch(pageable, query, start.toLocalDate(), null);

        assertEquals(1, result.getTotalElements());
        verify(eventRepository, never()).findByNameContainingIgnoreCase(anyString(), any(Pageable.class));
    }

    @Test
    void eventsSearch_WithDates_ShouldFilterByDates() {
        String query = "test";
        LocalDateTime start = LocalDateTime.of(LocalDate.now(), LocalTime.MIDNIGHT);
        LocalDateTime end = LocalDateTime.of(start.plusDays(5).toLocalDate(), LocalTime.of(23,59));
        Page<Event> eventPage = new PageImpl<>(List.of(event));

        when(eventRepository.findByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(query, start, end, pageable))
                .thenReturn(eventPage);

        Page<EventSummaryDTO> result = searchService.eventsSearch(pageable, query, start.toLocalDate(), end.toLocalDate());

        assertEquals(1, result.getTotalElements());
        verify(eventRepository).findByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(query, start, end, pageable);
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
