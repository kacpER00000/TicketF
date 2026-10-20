package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.List;

@Entity
@Table(name="Seat", schema = "ticketf")
@SQLDelete(sql = "UPDATE seat SET is_active = false WHERE seat_id = ?")
@SQLRestriction("is_active=true")
@NoArgsConstructor
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="seat_id")
    @Setter
    @Getter
    private Long seatId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="location_id")
    @JsonIgnore
    @Setter
    @Getter
    private Location location;

//    @Column(name="sector")
//    @Setter
//    @Getter
//    private String sector;

    @Column(name="row_number")
    @Setter
    @Getter
    private Integer rowNumber;

    @Column(name="seat_number")
    @Setter
    @Getter
    private Integer seatNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sector_id")
    @JsonIgnore
    @Setter
    @Getter
    private Sector sector;

    @OneToMany(mappedBy = "seat", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    private List<EventSeat> eventSeats;

    @Column(name="is_active")
    @Setter
    @Getter
    private boolean isActive=true;

    Seat(Location location, String sector, Integer rowNumber, Integer seatNumber) {
        this.location = location;
//        this.sector = sector;
        this.rowNumber = rowNumber;
        this.seatNumber = seatNumber;
    }

    public void addEventSeat(EventSeat eventSeat) {
        this.eventSeats.add(eventSeat);
        eventSeat.setSeat(this);
    }

    public void removeEventSeat(EventSeat eventSeat) {
        this.eventSeats.remove(eventSeat);
        eventSeat.setSeat(null);
    }


}
