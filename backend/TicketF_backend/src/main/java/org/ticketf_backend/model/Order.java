package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name="Order",schema = "ticketf")
@Data
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="order_id")
    @Setter
    @Getter
    private Long orderId;
    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name="user_id")
    @JsonIgnore
    @Setter
    @Getter
    private User user;
    @Column(name="status")
    @Setter
    @Getter
    private String status;
    @Column(name="total_amount")
    @Setter
    @Getter
    private Float totalAmount;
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

    Order(User user, String status, Float totalAmount) {
        this.user = user;
        this.status = status;
        this.totalAmount = totalAmount;
    }

    public void addPayment(Payment payment) {
        this.payments.add(payment);
    }

    public void removePayment(Payment payment) {
        this.payments.remove(payment);
    }

    public void addTicket(Ticket ticket) {
        this.tickets.add(ticket);
    }

    public void removeTicket(Ticket ticket) {
        this.tickets.remove(ticket);
    }
}
