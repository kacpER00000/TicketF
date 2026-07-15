package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name="Event", schema = "ticketf")
@Data
@NoArgsConstructor
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="event_id")
    @Setter
    @Getter
    private Long eventId;

    @Column(name="name")
    @Setter
    @Getter
    private String name;

    @Column(name="start_date")
    @Setter
    @Getter
    private LocalDateTime startDate;

    @Column(name="end_date")
    @Setter
    @Getter
    private LocalDateTime endDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="location_id")
    @JsonIgnore
    @Setter
    @Getter
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="organizer_id")
    @JsonIgnore
    @Setter
    @Getter
    private Organizer organizer;

    @Column(name="description")
    @Setter
    @Getter
    private String description;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "Event_Artist",
        schema = "ticketf",
        joinColumns = @JoinColumn(name = "event_id"),
        inverseJoinColumns = @JoinColumn(name = "artist_id")
    )
    @JsonIgnore
    @Setter
    @Getter
    private List<Artist> artists;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    @Setter
    @Getter
    private List<Ticket> tickets;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    @Setter
    @Getter
    private List<EventSeat> eventSeats;

    @Column(name="img_url")
    @Getter
    @Setter
    private String imgUrl;
    @Column(name="img_id")
    @Getter
    @Setter
    private String imgId;

    Event(String name, LocalDateTime startDate, LocalDateTime endDate, Location location, Organizer organizer, String description) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.location = location;
        this.organizer = organizer;
        this.description = description;
    }
}
