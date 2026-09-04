package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="Payment", schema = "ticketf")
@NoArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="payment_id")
    @Setter
    @Getter
    private UUID paymentId;

    @Column(name="payment_intent_id")
    @Setter
    @Getter
    private String paymentIntentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="order_id")
    @JsonIgnore
    @Setter
    @Getter
    private Order order;

    @Column(name="amount")
    @Setter
    @Getter
    private BigDecimal amount;

    @Column(name="status")
    @Setter
    @Getter
    private String status;

    @Column(name="created_at")
    @CreationTimestamp
    @Setter
    @Getter
    private LocalDateTime createdAt;
}
