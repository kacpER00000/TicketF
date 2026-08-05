package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Location;

import java.util.List;

@Repository
public interface LocationRepository extends JpaRepository<Location, Long> {
    @Override
    @EntityGraph(attributePaths = {"city"})
    List<Location> findAll();

    @EntityGraph(attributePaths = {"city"})
    List<Location> findByCity_CityId(Long cityId);

    boolean existsByNameIgnoreCaseAndCity_CityId(String name, Long cityId);
}
