package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.ticketf_backend.status.EventType;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name="Event_Sector",schema = "ticketf")
@Setter
@Getter
public class EventSector {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    @JsonIgnore
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sector_id")
    @JsonIgnore
    private Sector sector;

    @OneToMany(mappedBy = "eventSector", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<EventSeat> eventSeats;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name="event_type")
    @Enumerated(EnumType.STRING)
    private EventType eventType;

    @Column(name="total_capacity")
    private Integer totalCapacity;

    @Column(name="available_tickets")
    private Integer availableTickets;

}
