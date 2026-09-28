package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.CitySummaryDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;
import org.ticketf_backend.status.EventStatus;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CityServiceTest {

    @Mock
    private CityRepository cityRepository;
    
    @Mock
    private LocationRepository locationRepository;
    
    @Mock
    private EventRepository eventRepository;
    
    @Mock
    private StringRedisTemplate redisTemplate;
    
    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @InjectMocks
    private CityService cityService;

    @Test
    public void shouldReturnAllCities() {
        City city1 = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city1, "cityId", 1L);
        city1.setImgUrl("url1");
        city1.setImgId("id1");
        
        City city2 = new City("KRK", "Krakow");
        ReflectionTestUtils.setField(city2, "cityId", 2L);
        city2.setImgUrl("url2");
        city2.setImgId("id2");

        when(cityRepository.findAll()).thenReturn(List.of(city1, city2));

        List<CitySummaryDTO> result = cityService.getAllCities();

        assertEquals(2, result.size());
        assertEquals("Warsaw", result.get(0).getCityName());
        assertEquals("url1", result.get(0).getImgUrl());
        assertEquals("Krakow", result.get(1).getCityName());
        assertEquals("url2", result.get(1).getImgUrl());
    }

    @Test
    public void shouldGetCityByIdSuccessfully() {
        Long cityId = 1L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", cityId);
        city.setImgUrl("url");
        city.setImgId("id");

        Location location =  mock(Location.class);
        when(location.getLocationId()).thenReturn(1L);
        when(location.getName()).thenReturn("Stadium");
        
        Event event = new Event();
        ReflectionTestUtils.setField(event, "eventId", 1L);
        event.setName("Concert");
        event.setEventStatus(EventStatus.PUBLISHED);

        when(location.getEvents()).thenReturn(List.of(event));

        when(cityRepository.findCityWithLocations(cityId)).thenReturn(Optional.of(city));
        when(locationRepository.fetchEventsForLocations(cityId)).thenReturn(List.of(location));
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRange("ranking:city:" + cityId + ":events", 0, 9))
                .thenReturn(Set.of("1"));
        when(eventRepository.findAllByEventIdIn(List.of(1L))).thenReturn(List.of(event));

        CityDTO cityDTO = cityService.getCityById(cityId);

        assertNotNull(cityDTO);
        assertEquals(cityId, cityDTO.getCityId());
        assertEquals("WAW", cityDTO.getCityCode());
        assertEquals("Warsaw", cityDTO.getCityName());
        assertEquals("url", cityDTO.getImgUrl());
        assertEquals("id", cityDTO.getImgId());
        assertEquals(1, cityDTO.getLocations().size());
        assertEquals(1, cityDTO.getTrendingEvents().size());
        assertEquals(1, cityDTO.getAllEvents().size());
    }

    @Test
    public void shouldThrowExceptionWhenCityNotFoundById() {
        Long cityId = 99L;
        when(cityRepository.findCityWithLocations(cityId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> cityService.getCityById(cityId));
    }

    @Test
    public void shouldAddCitySuccessfully() {
        AddCityRequest request = new AddCityRequest();
        request.setCityCode("WAW");
        request.setCityName("Warsaw");

        City cityToSave = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(cityToSave, "cityId", 1L);

        when(cityRepository.existsByCityNameIgnoreCase("Warsaw")).thenReturn(false);
        when(cityRepository.save(any(City.class))).thenReturn(cityToSave);

        CitySummaryDTO result = cityService.addCity(request);

        assertNotNull(result);
        assertEquals(1L, result.getCityId());
        assertEquals("Warsaw", result.getCityName());
        verify(cityRepository, times(1)).save(any(City.class));
    }

    @Test
    public void shouldThrowExceptionWhenAddingDuplicateCity() {
        AddCityRequest request = new AddCityRequest();
        request.setCityCode("WAW");
        request.setCityName("Warsaw");

        when(cityRepository.existsByCityNameIgnoreCase("Warsaw")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> cityService.addCity(request));
        verify(cityRepository, never()).save(any(City.class));
    }

    @Test
    public void shouldUpdateCitySuccessfully() {
        UpdateCityRequest request = new UpdateCityRequest();
        request.setCityId(1L);
        request.setCityCode("WAW2");
        request.setCityName("Warsaw New");

        City existingCity = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(existingCity, "cityId", 1L);

        when(cityRepository.findById(1L)).thenReturn(Optional.of(existingCity));

        CitySummaryDTO updatedDTO = cityService.updateCity(request);

        assertNotNull(updatedDTO);
        assertEquals(1L, updatedDTO.getCityId());
        assertEquals("WAW2", updatedDTO.getCityCode());
        assertEquals("Warsaw New", updatedDTO.getCityName());
    }

    @Test
    public void shouldThrowExceptionWhenUpdatingNonExistentCity() {
        UpdateCityRequest request = new UpdateCityRequest();
        request.setCityId(99L);
        request.setCityCode("WAW2");
        request.setCityName("Warsaw New");

        when(cityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> cityService.updateCity(request));
    }

    @Test
    public void shouldReturnMostPopularCities() {
        City city1 = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city1, "cityId", 1L);
        City city2 = new City("KRK", "Krakow");
        ReflectionTestUtils.setField(city2, "cityId", 2L);

        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRange("ranking:cities", 0, 9))
                .thenReturn(new LinkedHashSet<>(List.of("1", "2")));
        when(cityRepository.findAllByCityIdIn(List.of(1L, 2L))).thenReturn(List.of(city1, city2));

        List<CitySummaryDTO> result = cityService.getTheMostPopularCities();

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getCityId());
        assertEquals(2L, result.get(1).getCityId());
    }
}
