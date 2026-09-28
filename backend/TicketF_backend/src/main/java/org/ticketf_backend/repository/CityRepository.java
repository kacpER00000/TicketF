package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.City;

import java.util.List;
import java.util.Optional;

@Repository
public interface CityRepository extends JpaRepository<City, Long> {

    @Query("SELECT c FROM City c LEFT JOIN FETCH c.locations WHERE c.cityId = :cityId")
    Optional<City> findCityWithLocations(@Param("cityId") Long cityId);

    List<City> findAllByCityIdIn(List<Long> cityIds);
    boolean existsByCityNameIgnoreCase(String cityName);
}
