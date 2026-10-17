package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.ticketf_backend.status.EventSeatStatus;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name="Event_Seat", schema = "ticketf")
@NoArgsConstructor
public class EventSeat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id")
    @Setter
    @Getter
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="event_sector_id")
    @JsonIgnore
    @Setter
    @Getter
    private EventSector eventSector;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="seat_id")
    @JsonIgnore
    @Setter
    @Getter
    private Seat seat;

    @Column(name="status")
    @Enumerated(EnumType.STRING)
    @Setter
    @Getter
    private EventSeatStatus status = EventSeatStatus.FREE;

    @Column(name="price")
    @Setter
    @Getter
    private BigDecimal price;

    @OneToMany(mappedBy = "eventSeat", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    private List<Ticket> tickets;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "eventSeat")
    @JsonIgnore
    @Getter
    private List<OrderItem> orderItems;

    EventSeat(Event event, Seat seat, BigDecimal price) {
//        this.event = event;
        this.seat = seat;
        this.price = price;
    }

    public void addTicket(Ticket ticket) {
        this.tickets.add(ticket);
        ticket.setEventSeat(this);
    }

    public void removeTicket(Ticket ticket) {
        this.tickets.remove(ticket);
        ticket.setEventSeat(null);
    }
}
