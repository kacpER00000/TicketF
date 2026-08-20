package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Seat;

import java.util.Collection;
import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    @EntityGraph(attributePaths = {"location.city"})
    List<Seat> findByLocation_LocationId(Long locationId);

    @EntityGraph(attributePaths = {"location.city"})
    List<Seat> findByLocation_LocationIdAndSector(Long locationId, String sector);

    @EntityGraph(attributePaths = {"location.city"})
    List<Seat> findByLocation_LocationIdAndSectorAndRowNumber(Long locationId, String sector, Integer rowNumber);

    @EntityGraph(attributePaths = {"location.city"})
    List<Seat> findByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(Long locationId, String sector, Integer rowNumber, List<Integer> seatNumbers);

    boolean existsByLocation_LocationIdAndSectorAndRowNumberAndSeatNumberIn(Long locationLocationId, String sector, Integer rowNumber, Collection<Integer> seatNumbers);

    @Modifying
    @Transactional
    @Query("UPDATE Seat s SET s.isActive = false WHERE s.location.locationId = :locationId AND s.sector = :sector")
    long deleteByLocationIdAndSector(@Param("locationId") Long locationId, @Param("sector") String sector);

    @Modifying
    @Transactional
    @Query("UPDATE Seat s SET s.isActive = false WHERE s.location.locationId = :locationId AND s.sector = :sector AND s.rowNumber = :rowNumber")
    long deleteByLocationIdAndSectorAndRowNumber(@Param("locationId") Long locationId, @Param("sector") String sector, @Param("rowNumber") Integer rowNumber);

    @Modifying
    @Transactional
    @Query("UPDATE Seat s SET s.isActive = false WHERE s.seatId in :seatsIds")
    void softDeleteAllByIdInBatch(@Param("seatsIds") List<Long> seatsIds);

}
