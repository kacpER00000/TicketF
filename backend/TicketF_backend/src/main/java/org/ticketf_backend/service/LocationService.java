package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.Artist;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;
import org.ticketf_backend.status.EventStatus;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class LocationService {
    private final LocationRepository locationRepository;
    private final ArtistRepository artistRepository;
    private final CityRepository cityRepository;

    public Page<LocationSummaryDTO> getAllLocations(Pageable pageable) {
        return locationRepository.findAll(pageable).map(DTOMapper::toLocationSummaryDTO);
    }

    public LocationDTO getLocationById(Long locationId) {
        List<Artist> artistsPerformedInLocation = artistRepository.findAllByEventArtists_Event_Location_LocationIdAndEventArtists_Event_EventStatus(locationId, EventStatus.ARCHIVED);

        return locationRepository.findById(locationId)
                .map(l -> DTOMapper.toLocationDTO(l, artistsPerformedInLocation))
                .orElseThrow(() -> new NoSuchElementException("Location with this ID doesn't exist"));
    }

    public List<LocationSummaryDTO> getLocationsByCityId(Long cityId) {
        if (!cityRepository.existsById(cityId)) {
            throw new NoSuchElementException("City with this ID doesn't exist");
        }
        return locationRepository.findByCity_CityId(cityId).stream().map(DTOMapper::toLocationSummaryDTO).toList();
    }

    @Transactional
    public LocationSummaryDTO addLocation(AddLocationRequest locationRequest) {
        City city = cityRepository.findById(locationRequest.getCityId())
                .orElseThrow(() -> new NoSuchElementException("City with this ID doesn't exist"));

        if (locationRepository.existsByNameIgnoreCaseAndCity_CityId(locationRequest.getName(), locationRequest.getCityId())) {
            throw new IllegalArgumentException("Location with this name already exists in this city.");
        }

        Location location = new Location(city, locationRequest.getStreet(), locationRequest.getName(), locationRequest.getImgUrl(), locationRequest.getImgId());
        Location savedLocation = locationRepository.save(location);
        return DTOMapper.toLocationSummaryDTO(savedLocation);
    }

    @Transactional
    public LocationSummaryDTO updateLocation(UpdateLocationRequest locationRequest) {
        Location location = locationRepository.findById(locationRequest.getLocationId())
                .orElseThrow(() -> new NoSuchElementException("Location with this ID doesn't exist"));

        if (locationRequest.getCityId() != null) {
            City city = cityRepository.findById(locationRequest.getCityId())
                    .orElseThrow(() -> new NoSuchElementException("City with this ID doesn't exist"));
            location.setCity(city);
        }

        if (locationRequest.getStreet() != null) {
            location.setStreet(locationRequest.getStreet());
        }

        if (locationRequest.getName() != null) {
            location.setName(locationRequest.getName());
        }

        if (Boolean.TRUE.equals(locationRequest.getImageChanged())) {
            location.setImgId(locationRequest.getImgId());
            location.setImgUrl(locationRequest.getImgUrl());
        }

        return DTOMapper.toLocationSummaryDTO(location);
    }
}
