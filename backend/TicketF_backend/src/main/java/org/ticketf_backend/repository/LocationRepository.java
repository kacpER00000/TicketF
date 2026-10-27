package org.ticketf_backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Location;

import java.util.List;
import java.util.Optional;

@Repository
public interface LocationRepository extends JpaRepository<Location, Long> {
    @Override
    @EntityGraph(attributePaths = {"city"})
    List<Location> findAll();

    @EntityGraph(attributePaths = {"city"})
    Page<Location> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"sectors","city"})
    Optional<Location> findById(Long locationId);

    @Query("SELECT DISTINCT l FROM Location l LEFT JOIN FETCH l.events WHERE l.city.cityId = :cityId")
    List<Location> fetchEventsForLocations(@Param("cityId") Long cityId);

    @EntityGraph(attributePaths = {"city"})
    List<Location> findByCity_CityId(Long cityId);

    @EntityGraph(attributePaths = {"city"})
    List<Location> findTop3ByNameContainingIgnoreCase(String name);

    @EntityGraph(attributePaths = {"city"})
    Page<Location> findByNameContainingIgnoreCase(String name, Pageable pageable);

    boolean existsByNameIgnoreCaseAndCity_CityId(String name, Long cityId);
}
