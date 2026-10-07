package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LocationServiceTest {

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private CityRepository cityRepository;

    @Mock
    private ArtistRepository artistRepository;

    @InjectMocks
    private LocationService locationService;

    @Test
    public void shouldReturnAllLocations() {
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);

        Location loc1 = new Location(city, "Street 1", "Stadium", "http://img1", "img1");
        loc1.setLocationId(10L);
        Location loc2 = new Location(city, "Street 2", "Arena", "http://img2", "img2");
        loc2.setLocationId(20L);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Location> page = new PageImpl<>(List.of(loc1, loc2), pageable, 2);

        when(locationRepository.findAll(pageable)).thenReturn(page);

        Page<LocationSummaryDTO> result = locationService.getAllLocations(pageable);

        assertEquals(2, result.getContent().size());
        assertEquals("Stadium", result.getContent().get(0).getName());
        assertEquals("Arena", result.getContent().get(1).getName());
    }

    @Test
    public void shouldGetLocationByIdSuccessfully() {
        Long locationId = 10L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", 1L);

        Location loc = new Location(city, "Street 1", "Stadium", "http://img1", "img1");
        loc.setLocationId(locationId);

        when(locationRepository.findById(locationId)).thenReturn(Optional.of(loc));

        LocationDTO dto = locationService.getLocationById(locationId);

        assertNotNull(dto);
        assertEquals(locationId, dto.getLocationId());
        assertEquals("Stadium", dto.getName());
        assertEquals("Warsaw", dto.getCity().getCityName());
    }

    @Test
    public void shouldThrowExceptionWhenLocationNotFoundById() {
        Long locationId = 99L;
        when(locationRepository.findById(locationId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> locationService.getLocationById(locationId));
    }

    @Test
    public void shouldGetLocationsByCityIdSuccessfully() {
        Long cityId = 1L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", cityId);

        Location loc = new Location(city, "Street 1", "Stadium", "http://img1", "img1");
        loc.setLocationId(10L);

        when(cityRepository.existsById(cityId)).thenReturn(true);
        when(locationRepository.findByCity_CityId(cityId)).thenReturn(List.of(loc));

        List<LocationSummaryDTO> result = locationService.getLocationsByCityId(cityId);

        assertEquals(1, result.size());
        assertEquals("Stadium", result.get(0).getName());
    }

    @Test
    public void shouldThrowExceptionWhenCityNotFoundForLocations() {
        Long cityId = 99L;
        when(cityRepository.existsById(cityId)).thenReturn(false);

        assertThrows(NoSuchElementException.class, () -> locationService.getLocationsByCityId(cityId));
    }

    @Test
    public void shouldAddLocationSuccessfully() {
        Long cityId = 1L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", cityId);

        AddLocationRequest request = new AddLocationRequest(cityId, "Main Street", "Arena", "http://img", "img1");
        Location savedLocation = new Location(city, "Main Street", "Arena", "http://img", "img1");
        savedLocation.setLocationId(10L);

        when(cityRepository.findById(cityId)).thenReturn(Optional.of(city));
        when(locationRepository.existsByNameIgnoreCaseAndCity_CityId("Arena", cityId)).thenReturn(false);
        when(locationRepository.save(any(Location.class))).thenReturn(savedLocation);

        LocationSummaryDTO result = locationService.addLocation(request);

        assertNotNull(result);
        assertEquals(10L, result.getLocationId());
        assertEquals("Arena", result.getName());
        verify(locationRepository, times(1)).save(any(Location.class));
    }

    @Test
    public void shouldThrowExceptionWhenAddingLocationWithMissingCity() {
        AddLocationRequest request = new AddLocationRequest(99L, "Main Street", "Arena", "http://img", "img1");
        when(cityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> locationService.addLocation(request));
        verify(locationRepository, never()).save(any(Location.class));
    }

    @Test
    public void shouldThrowExceptionWhenAddingDuplicateLocationInCity() {
        Long cityId = 1L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", cityId);

        AddLocationRequest request = new AddLocationRequest(cityId, "Main Street", "Arena", "http://img", "img1");

        when(cityRepository.findById(cityId)).thenReturn(Optional.of(city));
        when(locationRepository.existsByNameIgnoreCaseAndCity_CityId("Arena", cityId)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> locationService.addLocation(request));
        verify(locationRepository, never()).save(any(Location.class));
    }

    @Test
    public void shouldUpdateLocationSuccessfully() {
        Long locationId = 10L;
        Long newCityId = 2L;

        City oldCity = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(oldCity, "cityId", 1L);

        City newCity = new City("KRK", "Krakow");
        ReflectionTestUtils.setField(newCity, "cityId", newCityId);

        Location existingLocation = new Location(oldCity, "Old Street", "Old Arena", "http://old", "oldImg");
        existingLocation.setLocationId(locationId);

        UpdateLocationRequest request = new UpdateLocationRequest();
        request.setLocationId(locationId);
        request.setCityId(newCityId);
        request.setStreet("New Street");
        request.setName("New Arena");
        request.setImageChanged(true);
        request.setImgId("newImg");
        request.setImgUrl("http://new");

        when(locationRepository.findById(locationId)).thenReturn(Optional.of(existingLocation));
        when(cityRepository.findById(newCityId)).thenReturn(Optional.of(newCity));

        LocationSummaryDTO updated = locationService.updateLocation(request);

        assertNotNull(updated);
        assertEquals(locationId, updated.getLocationId());
        assertEquals("New Arena", updated.getName());
        assertEquals("New Street", updated.getStreet());
        assertEquals("Krakow", updated.getCity().getCityName());
        assertEquals("newImg", updated.getImgId());
        assertEquals("http://new", updated.getImgUrl());
    }

    @Test
    public void shouldThrowExceptionWhenUpdatingNonExistentLocation() {
        UpdateLocationRequest request = new UpdateLocationRequest(99L, null, null, null, false, null, null);
        when(locationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> locationService.updateLocation(request));
    }
}
