package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="Ticket", schema = "ticketf")
@NoArgsConstructor
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="ticket_id")
    @Setter
    @Getter
    private UUID ticketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="owner_id")
    @JsonIgnore
    @Setter
    @Getter
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="order_id")
    @JsonIgnore
    @Setter
    @Getter
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="event_seat_id")
    @JsonIgnore
    @Setter
    @Getter
    private EventSeat eventSeat;

    @Column(name="created_at")
    @CreationTimestamp
    @Setter
    @Getter
    private LocalDateTime createdAt;

    Ticket(User owner, Order order, EventSeat eventSeat) {
        this.owner = owner;
        this.order = order;
        this.eventSeat = eventSeat;
    }
}
