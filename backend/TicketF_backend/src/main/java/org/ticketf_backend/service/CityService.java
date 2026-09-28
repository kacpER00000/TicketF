package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.CitySummaryDTO;
import org.ticketf_backend.mapper.DTOMapper;
import org.ticketf_backend.model.City;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.repository.CityRepository;
import org.ticketf_backend.repository.EventRepository;
import org.ticketf_backend.repository.LocationRepository;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;
import org.ticketf_backend.status.EventStatus;

import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CityService {
    static final int RECOMMENDATIONS_SIZE = 10;
    private final CityRepository cityRepository;
    private final LocationRepository locationRepository;
    private final EventRepository eventRepository;
    private final StringRedisTemplate redisTemplate;

    public List<CitySummaryDTO> getAllCities(){
        return cityRepository.findAll().stream().map(DTOMapper::toCitySummaryDTO).toList();
    }

    @Transactional(readOnly = true)
    public CityDTO getCityById(Long cityId){
        City city = cityRepository.findCityWithLocations(cityId).orElseThrow(() -> new NoSuchElementException("City with this ID doesn't exist"));
        List<Location> locations = locationRepository.fetchEventsForLocations(cityId);
        List<Event> trendingEvents = getTrendingEventsForCity(cityId);
        List<Event> events = locations.stream().flatMap(
                l -> l.getEvents().stream().filter(
                        event -> event.getEventStatus().equals(EventStatus.PUBLISHED)
                )).toList();
        return DTOMapper.toCityDTO(city, locations, trendingEvents, events);
    }

    public CitySummaryDTO addCity(AddCityRequest cityRequest){
        if(cityRepository.existsByCityNameIgnoreCase(cityRequest.getCityName())){
            throw new IllegalArgumentException("This city already exists");
        }
        City city = new City(cityRequest.getCityCode(), cityRequest.getCityName());
        return DTOMapper.toCitySummaryDTO(cityRepository.save(city));
    }

    @Transactional
    public CitySummaryDTO updateCity(UpdateCityRequest cityRequest){
        City city = cityRepository.findById(cityRequest.getCityId()).orElseThrow(() -> new NoSuchElementException("City with this ID don't exists"));
        if(cityRequest.getCityCode() != null){
            city.setCityCode(cityRequest.getCityCode());
        }
        if(cityRequest.getCityName() != null){
            city.setCityName(cityRequest.getCityName());
        }
        return DTOMapper.toCitySummaryDTO(city);
    }

    @Transactional(readOnly = true)
    public List<CitySummaryDTO> getTheMostPopularCities(){
        List<Long> rankedCityIds = redisTemplate.opsForZSet().reverseRange("ranking:cities",0,RECOMMENDATIONS_SIZE-1).stream().map(Long::parseLong).toList();

        List<City> cities =  cityRepository.findAllByCityIdIn(rankedCityIds);

        return rankedCityIds.stream()
                .map(id -> cities.stream()
                        .filter(c -> c.getCityId().equals(id))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .map(DTOMapper::toCitySummaryDTO)
                .toList();
    }

    private List<Event> getTrendingEventsForCity(Long cityId){
        List<Long> trendingEventsIds = redisTemplate.opsForZSet().reverseRange("ranking:city:" + cityId + ":events", 0, RECOMMENDATIONS_SIZE-1).stream().map(Long::parseLong).toList();

        if (trendingEventsIds.isEmpty()) return Collections.emptyList();

        List<Event> events = eventRepository.findAllByEventIdIn(trendingEventsIds);
        return trendingEventsIds.stream()
                .map(id -> events.stream()
                        .filter(e -> e.getEventId().equals(id))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }
}
