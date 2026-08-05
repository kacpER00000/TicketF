package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class CityService {
    private final CityRepository cityRepository;

    public List<CityDTO> getAllCities(){
        return cityRepository.findAll().stream().map(this::mapToDTO).toList();
    }

    public CityDTO getCityById(Long cityId){
        return cityRepository.findById(cityId).map(this::mapToDTO).orElseThrow(() -> new NoSuchElementException("City with this ID don't exists"));
    }

    public CityDTO addCity(AddCityRequest cityRequest){
        if(cityRepository.existsByCityNameIgnoreCase(cityRequest.getCityName())){
            throw new IllegalArgumentException("This city already exists");
        }
        City city = new City(cityRequest.getCityCode(), cityRequest.getCityName());
        return mapToDTO(cityRepository.save(city));
    }

    @Transactional
    public CityDTO updateCity(UpdateCityRequest cityRequest){
        City city = cityRepository.findById(cityRequest.getCityId()).orElseThrow(() -> new NoSuchElementException("City with this ID don't exists"));
        if(cityRequest.getCityCode() != null){
            city.setCityCode(cityRequest.getCityCode());
        }
        if(cityRequest.getCityName() != null){
            city.setCityName(cityRequest.getCityName());
        }
        return mapToDTO(city);
    }

    private CityDTO mapToDTO(City city){
        return new CityDTO(city.getCityId(),city.getCityCode(),city.getCityName());
    }
}
