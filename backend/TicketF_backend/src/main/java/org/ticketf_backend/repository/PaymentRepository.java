package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Payment;
import org.ticketf_backend.status.PaymentStatus;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    @Modifying
    @Query("UPDATE Payment p SET p.status = 'CANCELLED' WHERE p.order.orderId = :orderId")
    void cancelPaymentByOrderId(@Param("orderId") UUID orderId);

    Optional<Payment> findByOrder_OrderIdAndStatus(UUID orderId, PaymentStatus status);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.order o LEFT JOIN FETCH o.user u LEFT JOIN FETCH o.event WHERE p.paymentId = :id")
    Optional<Payment> findByIdWithOrderAndEvent(@Param("id") UUID paymentId);

    Optional<Payment> findByPaymentIntentId(String paymentIntentId);
}
