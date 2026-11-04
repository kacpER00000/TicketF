package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderItems oi LEFT JOIN FETCH oi.eventSeat es LEFT JOIN FETCH es.seat LEFT JOIN FETCH es.eventSector LEFT JOIN FETCH oi.eventSector WHERE o.orderId = :id")
    Optional<Order> findByIdWithItems(@Param("id") UUID id);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.user LEFT JOIN FETCH o.event LEFT JOIN FETCH o.orderItems oi LEFT JOIN FETCH oi.eventSeat es LEFT JOIN FETCH es.seat LEFT JOIN FETCH es.eventSector LEFT JOIN FETCH oi.eventSector WHERE o.orderId = :id")
    Optional<Order> findByIdWithItemsAndUser(@Param("id") UUID id);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.event LEFT JOIN FETCH o.orderItems oi LEFT JOIN FETCH oi.eventSeat es LEFT JOIN FETCH es.seat LEFT JOIN FETCH es.eventSector LEFT JOIN FETCH oi.eventSector WHERE o.orderId = :id")
    Optional<Order> findByIdWithEventAndItems(@Param("id") UUID id);

    Optional<Order> findByCartId(UUID cartId);

    @Override
    @EntityGraph(attributePaths = {"orderItems.eventSeat.seat", "orderItems.eventSeat.eventSector.sector", "orderItems.eventSector.sector", "user","event"})
    Optional<Order> findById(UUID uuid);

    @EntityGraph(attributePaths = {"orderItems.eventSeat.seat", "orderItems.eventSeat.eventSector.sector", "orderItems.eventSector.sector", "user"})
    List<Order> findByUser_UserId(UUID userId);
}
