package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name="Ticket", schema = "ticketf")
@Data
@NoArgsConstructor
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ticket_id")
    @Setter
    @Getter
    private Long ticketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="owner_id")
    @JsonIgnore
    @Setter
    @Getter
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="event_id")
    @JsonIgnore
    @Setter
    @Getter
    private Event event;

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

    Ticket(User owner, Event event, Order order, EventSeat eventSeat) {
        this.owner = owner;
        this.event = event;
        this.order = order;
        this.eventSeat = eventSeat;
    }
}
