package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.EventSeat;

@Repository
public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {
}
