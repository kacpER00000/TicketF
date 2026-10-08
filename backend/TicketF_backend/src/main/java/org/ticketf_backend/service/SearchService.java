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

import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final EventRepository eventRepository;
    private final ArtistRepository artistRepository;
    private final LocationRepository locationRepository;

    public SearchProposedDTO proposedSearch(String query){
        List<Event> events = eventRepository.findTop3ByNameContainingIgnoreCase(query);

        List<Artist> artists = artistRepository.findTop3ByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query,query);

        List<Location> locations = locationRepository.findTop3ByNameContainingIgnoreCase(query);

        return DTOMapper.toSearchProposedDTO(events, artists, locations);
    }

    public Page<EventSummaryDTO> eventsSearch(Pageable pageable, String query){
        Page<Event> events = eventRepository.findByNameContainingIgnoreCase(query, pageable);
        return events.map(DTOMapper::toEventSummaryDTO);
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
