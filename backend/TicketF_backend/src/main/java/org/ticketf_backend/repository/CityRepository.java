package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.model.City;

import java.util.List;

@Repository
public interface CityRepository extends JpaRepository<City, Long> {
    List<City> findAllByCityIdIn(List<Long> cityIds);
    boolean existsByCityNameIgnoreCase(String cityName);
}
