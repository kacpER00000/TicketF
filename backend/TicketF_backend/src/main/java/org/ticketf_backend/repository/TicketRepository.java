package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Ticket;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    @EntityGraph(attributePaths = {"order.user","eventSector","eventSeat"})
    List<Ticket> findAllByOrder_OrderId(UUID orderId);

    @EntityGraph(attributePaths = {"order.user","eventSector","eventSeat"})
    List<Ticket> findAllByOrder_OrderIdAndTicketIdIn(UUID orderId,Collection<UUID> ticketId);
}
