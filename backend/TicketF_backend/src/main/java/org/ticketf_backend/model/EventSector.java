package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.ticketf_backend.status.SectorType;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name="Event_Sector",schema = "ticketf")
@NoArgsConstructor
@Setter
@Getter
public class EventSector {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="event_sector_id")
    private Long eventSectorId;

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
    private SectorType sectorType;

    @Column(name="total_capacity")
    private Integer totalCapacity;

    @Column(name="available_tickets")
    private Integer availableTickets;

    @OneToMany(mappedBy = "eventSector", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<OrderItem> orderItems;

    public EventSector(Event event, Sector sector, BigDecimal price, SectorType sectorType, Integer totalCapacity) {
        this.event = event;
        this.sector = sector;
        this.price = price;
        this.sectorType = sectorType;
        this.totalCapacity = totalCapacity;
    }
}
