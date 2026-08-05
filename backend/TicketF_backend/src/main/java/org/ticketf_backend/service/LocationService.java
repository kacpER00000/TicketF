package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class LocationService {
    private final LocationRepository locationRepository;
    private final CityRepository cityRepository;

    public List<LocationDTO> getAllLocations() {
        return locationRepository.findAll().stream().map(this::mapToDTO).toList();
    }

    public LocationDTO getLocationById(Long locationId) {
        return locationRepository.findById(locationId)
                .map(this::mapToDTO)
                .orElseThrow(() -> new NoSuchElementException("Location with this ID doesn't exist"));
    }

    public List<LocationDTO> getLocationsByCityId(Long cityId) {
        if (!cityRepository.existsById(cityId)) {
            throw new NoSuchElementException("City with this ID doesn't exist");
        }
        return locationRepository.findByCity_CityId(cityId).stream().map(this::mapToDTO).toList();
    }

    @Transactional
    public LocationDTO addLocation(AddLocationRequest locationRequest) {
        City city = cityRepository.findById(locationRequest.getCityId())
                .orElseThrow(() -> new NoSuchElementException("City with this ID doesn't exist"));

        if (locationRepository.existsByNameIgnoreCaseAndCity_CityId(locationRequest.getName(), locationRequest.getCityId())) {
            throw new IllegalArgumentException("Location with this name already exists in this city.");
        }

        Location location = new Location(city, locationRequest.getStreet(), locationRequest.getName(), locationRequest.getImgUrl(), locationRequest.getImgId());
        Location savedLocation = locationRepository.save(location);
        return mapToDTO(savedLocation);
    }

    @Transactional
    public LocationDTO updateLocation(UpdateLocationRequest locationRequest) {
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

        return mapToDTO(location);
    }

    private LocationDTO mapToDTO(Location location) {
        CityDTO cityDTO = null;
        if (location.getCity() != null) {
            cityDTO = new CityDTO(
                    location.getCity().getCityId(),
                    location.getCity().getCityCode(),
                    location.getCity().getCityName()
            );
        }
        return new LocationDTO(
                location.getLocationId(),
                location.getName(),
                location.getStreet(),
                cityDTO,
                location.getImgId(),
                location.getImgUrl()
        );
    }
}
