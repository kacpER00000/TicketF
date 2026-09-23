package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.ArtistDTO;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.request.AddArtistRequest;
import org.ticketf_backend.request.UpdateArtistRequest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ArtistService {
    static final int RECOMMENDATIONS_SIZE = 10;
    private final ArtistRepository artistRepository;
    private final StringRedisTemplate redisTemplate;

    public ArtistDTO getArtistById(Long artistId) {
        return artistRepository.findById(artistId)
                .map(this::mapArtistToDTO)
                .orElseThrow(() -> new NoSuchElementException("Artist with this ID doesn't exist"));
    }

    @Transactional
    public ArtistDTO addArtist(AddArtistRequest artistRequest) {
        if (artistRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(artistRequest.getFirstName(), artistRequest.getLastName())) {
            throw new IllegalArgumentException("Artist with this name already exists.");
        }

        Artist artist = new Artist();
        artist.setFirstName(artistRequest.getFirstName());
        artist.setLastName(artistRequest.getLastName());
        artist.setBirthDate(artistRequest.getBirthDate());
        artist.setBirthplace(artistRequest.getBirthplace());
        artist.setDescription(artistRequest.getDescription());
        artist.setImgId(artistRequest.getImgId());
        artist.setImgUrl(artistRequest.getImgUrl());

        Artist savedArtist = artistRepository.save(artist);
        return mapArtistToDTO(savedArtist);
    }

    @Transactional
    public ArtistDTO updateArtist(UpdateArtistRequest artistRequest) {
        Artist artist = artistRepository.findById(artistRequest.getArtistId())
                .orElseThrow(() -> new NoSuchElementException("Artist with this ID doesn't exist"));

        if (artistRequest.getFirstName() != null) {
            artist.setFirstName(artistRequest.getFirstName());
        }

        if (artistRequest.getLastName() != null) {
            artist.setLastName(artistRequest.getLastName());
        }

        if (artistRequest.getBirthDate() != null) {
            artist.setBirthDate(artistRequest.getBirthDate());
        }

        if (artistRequest.getBirthplace() != null) {
            artist.setBirthplace(artistRequest.getBirthplace());
        }

        if (artistRequest.getDescription() != null) {
            artist.setDescription(artistRequest.getDescription());
        }

        if (Boolean.TRUE.equals(artistRequest.getImageChanged())) {
            artist.setImgId(artistRequest.getImgId());
            artist.setImgUrl(artistRequest.getImgUrl());
        }

        return mapArtistToDTO(artist);
    }

    @Transactional(readOnly = true)
    public List<ArtistDTO> getTheMostPopularArtists() {
        List<Long> rankedArtistIds = redisTemplate.opsForZSet().reverseRange("ranking:artists", 0, RECOMMENDATIONS_SIZE-1).stream().map(Long::parseLong).toList();

        List<Artist> artists = artistRepository.findAllByArtistIdIn(rankedArtistIds);

        return rankedArtistIds.stream()
                .map(id -> artists.stream()
                        .filter(a -> a.getArtistId().equals(id))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .map(this::mapArtistToDTO)
                .toList();
    }

    private ArtistDTO mapArtistToDTO(Artist artist) {
        return new ArtistDTO(
                artist.getArtistId(),
                artist.getFirstName(),
                artist.getLastName(),
                artist.getBirthDate(),
                artist.getBirthplace(),
                artist.getDescription(),
                artist.getImgId(),
                artist.getImgUrl(),
                artist.getEventArtists().stream().map(this::mapEventToDTO).toList()

        );
    }

    private EventSummaryDTO mapEventToDTO(EventArtist eventArtist) {
        Event event =  eventArtist.getEvent();
        Location location = event.getLocation();
        City city = location.getCity();
        return new EventSummaryDTO(
                event.getEventId(),
                event.getName(),
                event.getStartDate(),
                event.getEndDate(),
                event.getImgId(),
                event.getImgUrl(),
                new LocationSummaryDTO(
                        location.getLocationId(),
                        location.getName(),
                        location.getStreet(),
                        new CityDTO(
                                city.getCityId(),
                                city.getCityCode(),
                                city.getCityName()
                        ),
                        location.getImgId(),
                        location.getImgUrl()
                ),
                event.getEventStatus(),
                event.getDescription()
        );
    }
}
