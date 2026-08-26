package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CityServiceTest {

    @Mock
    private CityRepository cityRepository;

    @InjectMocks
    private CityService cityService;

    @Test
    public void shouldReturnAllCities() {
        City city1 = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city1, "cityId", 1L);
        City city2 = new City("KRK", "Krakow");
        ReflectionTestUtils.setField(city2, "cityId", 2L);

        when(cityRepository.findAll()).thenReturn(List.of(city1, city2));

        List<CityDTO> result = cityService.getAllCities();

        assertEquals(2, result.size());
        assertEquals("Warsaw", result.get(0).getCityName());
        assertEquals("Krakow", result.get(1).getCityName());
    }

    @Test
    public void shouldGetCityByIdSuccessfully() {
        Long cityId = 1L;
        City city = new City("WAW", "Warsaw");
        ReflectionTestUtils.setField(city, "cityId", cityId);

        when(cityRepository.findById(cityId)).thenReturn(Optional.of(city));

        CityDTO cityDTO = cityService.getCityById(cityId);

        assertNotNull(cityDTO);
        assertEquals(cityId, cityDTO.getCityId());
        assertEquals("WAW", cityDTO.getCityCode());
        assertEquals("Warsaw", cityDTO.getCityName());
    }

    @Test
    public void shouldThrowExceptionWhenCityNotFoundById() {
        Long cityId = 99L;
        when(cityRepository.findById(cityId)).thenReturn(Optional.empty());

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

        CityDTO result = cityService.addCity(request);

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

        CityDTO updatedDTO = cityService.updateCity(request);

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
}
