package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.status.EventSeatStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {
    @Override
    @EntityGraph(attributePaths = {"seat", "eventSector.sector"})
    List<EventSeat> findAllById(Iterable<Long> ids);

    @Override
    @EntityGraph(attributePaths = {"seat", "eventSector.sector"})
    Optional<EventSeat> findById(Long id);

    @Modifying
    @Query("UPDATE EventSeat SET status = 'UNAVAILABLE' WHERE id in :ids")
    void markAsUnavailableByIdIn(@Param("ids") Iterable<Long> ids);

//    @Query("SELECT es.seat.seatId FROM EventSeat es WHERE es.event.eventId = :eventId AND es.seat.seatId IN :seatIds AND es.status != 'UNAVAILABLE'")
//    List<Long> findAssignedSeatIdsForEvent(@Param("eventId") Long eventId, @Param("seatIds") List<Long> seatIds);

//    @Query("""
//    SELECT COUNT(es)
//    FROM EventSeat es
//    WHERE es.event.eventId = :eventId
//      AND es.status != 'UNAVAILABLE'
//    """)
//    long countSeatsByEventId(Long eventId);
}
