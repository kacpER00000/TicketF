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

@Repository
public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {
    @Override
    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findAllById(Iterable<Long> ids);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findByEvent_EventId(Long eventId);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findALlByEvent_EventIdAndStatus(Long eventId, EventSeatStatus status);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findALlByEvent_EventIdAndSeat_SectorAndStatus(Long eventId, String sector, EventSeatStatus status);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findALlByEvent_EventIdAndSeat_SectorAndSeat_RowNumberAndStatus(Long event_eventId, String sector, Integer rowNumber, EventSeatStatus status);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findALlByEvent_EventIdAndSeat_SectorAndSeat_RowNumberAndSeat_SeatNumberInAndStatus(Long event_eventId, String sector, Integer rowNumber, List<Integer> seatNumbers, EventSeatStatus status);

    @Modifying
    @Query("UPDATE EventSeat SET status = 'UNAVAILABLE' WHERE id in :ids")
    void markAsUnavailableByIdIn(@Param("ids") List<Long> ids);

    @Query("SELECT es.seat.seatId FROM EventSeat es WHERE es.event.eventId = :eventId AND es.seat.seatId IN :seatIds AND es.status != 'UNAVAILABLE'")
    List<Long> findAssignedSeatIdsForEvent(@Param("eventId") Long eventId, @Param("seatIds") List<Long> seatIds);

    @Query("""
    SELECT COUNT(es)
    FROM EventSeat es
    WHERE es.event.eventId = :eventId
      AND es.status != 'UNAVAILABLE'
    """)
    long countSeatsByEventId(Long eventId);
}
