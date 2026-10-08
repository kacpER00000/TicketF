package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.ArtistSummaryDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.SearchProposedDTO;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.Artist;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.LocationRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final EventRepository eventRepository;
    private final ArtistRepository artistRepository;
    private final LocationRepository locationRepository;

    public SearchProposedDTO proposedSearch(String query, LocalDate startDate, LocalDate endDate){
        List<Event> events = (startDate == null && endDate == null)
                ? eventRepository.findTop3ByNameContainingIgnoreCase(query)
                : eventRepository.findTop3ByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
                        query, startOrMin(startDate), endOrMax(endDate));

        List<Artist> artists = artistRepository.findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query,query);

        List<Location> locations = locationRepository.findTop3ByNameContainingIgnoreCase(query);

        return DTOMapper.toSearchProposedDTO(events, artists, locations);
    }

    public Page<EventSummaryDTO> eventsSearch(Pageable pageable, String query, LocalDate startDate, LocalDate endDate){
        Page<Event> events = (startDate == null && endDate == null)
                ? eventRepository.findByNameContainingIgnoreCase(query, pageable)
                : eventRepository.findByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
                        query, startOrMin(startDate), endOrMax(endDate), pageable);
        return events.map(DTOMapper::toEventSummaryDTO);
    }

    private LocalDateTime startOrMin(LocalDate startDate){
        return startDate != null ? LocalDateTime.of(startDate, LocalTime.MIDNIGHT) : LocalDateTime.of(1970, 1, 1, 0, 0);
    }

    private LocalDateTime endOrMax(LocalDate endDate){
        return endDate != null ? LocalDateTime.of(endDate, LocalTime.of(23,59)) : LocalDateTime.of(9999, 12, 31, 23, 59);
    }

    public Page<LocationSummaryDTO> locationsSearch(Pageable pageable, String query){
        Page<Location> locations = locationRepository.findByNameContainingIgnoreCase(query, pageable);
        return locations.map(DTOMapper::toLocationSummaryDTO);
    }

    public Page<ArtistSummaryDTO> artistsSearch(Pageable pageable, String query){
        Page<Artist> artists = artistRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query,query, pageable);
        return artists.map(DTOMapper::toArtistSummaryDTO);
    }
}
