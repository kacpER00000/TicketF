package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.model.City;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CityService {
    static final int RECOMMENDATIONS_SIZE = 10;
    private final CityRepository cityRepository;
    private final StringRedisTemplate redisTemplate;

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

    @Transactional(readOnly = true)
    public List<CityDTO> getTheMostPopularCities(){
        List<Long> rankedCityIds = redisTemplate.opsForZSet().reverseRange("ranking:cities",0,RECOMMENDATIONS_SIZE-1).stream().map(Long::parseLong).toList();

        List<City> cities =  cityRepository.findAllByCityIdIn(rankedCityIds);

        return rankedCityIds.stream()
                .map(id -> cities.stream()
                        .filter(c -> c.getCityId().equals(id))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .map(this::mapToDTO)
                .toList();
    }

    private CityDTO mapToDTO(City city){
        return new CityDTO(city.getCityId(),city.getCityCode(),city.getCityName());
    }
}
