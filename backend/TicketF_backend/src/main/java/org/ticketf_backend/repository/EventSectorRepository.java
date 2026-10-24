package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.ticketf_backend.model.EventSector;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.SectorType;

import java.util.List;

public interface EventSectorRepository extends JpaRepository<EventSector, Long> {
    long countAllByEvent_EventIdAndSectorType(Long eventId, SectorType sectorType);

    long countAllByEvent_EventIdAndSectorTypeAndEventSeats_Status(Long eventId, SectorType sectorType, EventSeatStatus status);

    List<EventSector> findAllByEvent_EventId(Long eventId);

    @Query("""
        SELECT DISTINCT es FROM EventSector es\s
        LEFT JOIN FETCH es.eventSeats\s
        WHERE es.event.eventId = :eventId
       \s""")
    List<EventSector> findAllByEventIdWithSeats(@Param("eventId") Long eventId);
}
