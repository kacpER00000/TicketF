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

    @Column(name="street")
    @Setter
    @Getter
    private String street;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="city_id")
    @Getter
    @Setter
    private City city;

    @Column(name="img_url")
    @Getter
    @Setter
    private String imgUrl;
    @Column(name="img_id")
    @Getter
    @Setter
    private String imgId;

    @Column(name="description")
    @Getter
    @Setter
    private String description;

    public Location(City city, String street, String name, String imgUrl, String imgId){
        this.city = city;
        this.street = street;
        this.name = name;
        this.imgUrl = imgUrl;
        this.imgId = imgId;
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
