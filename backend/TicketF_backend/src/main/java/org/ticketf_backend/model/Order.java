package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import org.ticketf_backend.status.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name="Order",schema = "ticketf")
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="order_id")
    @Setter
    @Getter
    private UUID orderId;
    @Column(name="cart_id")
    @Setter
    @Getter
    private UUID cartId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="event_id")
    @JsonIgnore
    @Setter
    @Getter
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="user_id")
    @JsonIgnore
    @Setter
    @Getter
    private User user;
    @Column(name="status")
    @Enumerated(EnumType.STRING)
    @Setter
    @Getter
    private OrderStatus status = OrderStatus.PENDING;
    @Column(name="total_amount")
    @Setter
    @Getter
    private BigDecimal totalAmount;
    @Column(name="created_at")
    @Setter
    @Getter
    @CreationTimestamp
    private LocalDateTime createdAt;
    
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "order")
    @JsonIgnore
    @Getter
    private List<Payment> payments;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "order")
    @JsonIgnore
    @Getter
    private List<Ticket> tickets;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "order")
    @JsonIgnore
    @Getter
    private List<OrderItem> orderItems;

    public Order(UUID cartId, Event event, User user, BigDecimal totalAmount) {
        this.cartId = cartId;
        this.event = event;
        this.user = user;
        this.totalAmount = totalAmount;
    }

    public void addPayment(Payment payment) {
        this.payments.add(payment);
        payment.setOrder(this);
    }

    public void removePayment(Payment payment) {
        this.payments.remove(payment);
        payment.setOrder(null);
    }

    public void addTicket(Ticket ticket) {
        this.tickets.add(ticket);
        ticket.setOrder(this);
    }

    public void removeTicket(Ticket ticket) {
        this.tickets.remove(ticket);
        ticket.setOrder(null);
    }
}
