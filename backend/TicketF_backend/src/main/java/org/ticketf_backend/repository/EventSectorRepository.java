package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.SectorType;

import java.util.List;
import java.util.Optional;

public interface EventSectorRepository extends JpaRepository<EventSector, Long> {
    @Override
    @EntityGraph(attributePaths = {"sector"})
    List<EventSector> findAllById(Iterable<Long> ids);

    @Override
    @EntityGraph(attributePaths = {"event", "sector", "eventSeats"})
    Optional<EventSector> findById(Long id);

    long countAllByEvent_EventIdAndSectorType(Long eventId, SectorType sectorType);

    long countAllByEvent_EventIdAndSectorTypeAndEventSeats_Status(Long eventId, SectorType sectorType, EventSeatStatus status);

    @Query("""
        SELECT DISTINCT es FROM EventSector es 
        LEFT JOIN FETCH es.sector 
        LEFT JOIN FETCH es.eventSeats eSeat 
        LEFT JOIN FETCH eSeat.seat 
        WHERE es.event.eventId = :eventId
        """)
    List<EventSector> findAllByEventIdWithSeats(@Param("eventId") Long eventId);
}
