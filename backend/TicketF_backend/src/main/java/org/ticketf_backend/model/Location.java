package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name="Location", schema = "ticketf")
@NoArgsConstructor
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="location_id")
    @Setter
    @Getter
    private Long locationId;

    @Column(name="city_code")
    @Setter
    @Getter
    private String cityCode;

    @Column(name="name")
    @Setter
    @Getter
    private String name;

    @OneToMany(mappedBy = "location", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    private List<Event> events;

    @OneToMany(mappedBy = "location", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    private List<Seat> seats;

    @Column(name="img_url")
    @Getter
    @Setter
    private String imgUrl;
    @Column(name="img_id")
    @Getter
    @Setter
    private String imgId;

    Location(Long locationId, String cityCode, String name) {
        this.locationId = locationId;
        this.cityCode = cityCode;
        this.name = name;
    }

    public void addEvent(Event event) {
        this.events.add(event);
        event.setLocation(this);
    }

    public void removeEvent(Event event) {
        this.events.remove(event);
        event.setLocation(null);
    }

    public void addSeat(Seat seat) {
        this.seats.add(seat);
        seat.setLocation(this);
    }

    public void removeSeat(Seat seat) {
        this.seats.remove(seat);
        seat.setLocation(null);
    }
}
