package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.EventSeat;
import org.ticketf_backend.model.Seat;

import java.util.List;

@Repository
public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {
    @Override
    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findAllById(Iterable<Long> ids);

    @EntityGraph(attributePaths = {"seat"})
    List<EventSeat> findByEvent_EventId(Long eventId);

    @Query("SELECT es.seat.seatId FROM EventSeat es WHERE es.event.eventId = :eventId AND es.seat.seatId IN :seatIds")
    List<Long> findAssignedSeatIdsForEvent(@Param("eventId") Long eventId, @Param("seatIds") List<Long> seatIds);
}
