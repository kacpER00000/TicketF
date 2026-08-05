package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.City;

@Repository
public interface CityRepository extends JpaRepository<City, Long> {
    boolean existsByCityNameIgnoreCase(String cityName);
}
