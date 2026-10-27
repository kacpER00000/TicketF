package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.ticketf_backend.model.OrderItem;

import java.util.List;
import java.util.Optional;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    @Override
    @EntityGraph(attributePaths = {"order","eventSeat","eventSector"})
    List<OrderItem> findAllById(Iterable<Long> ids);

    @Override
    @EntityGraph(attributePaths = {"order","eventSeat","eventSector"})
    Optional<OrderItem> findById(Long id);
}
