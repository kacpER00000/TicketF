package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.ticketf_backend.status.EventStatus;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name="Event", schema = "ticketf")
@SQLDelete(sql = "UPDATE ticketf.event SET status = 'CANCELLED' WHERE event_id = ?")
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

    @OneToMany(mappedBy = "event", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    @BatchSize(size = 50)
    private List<EventArtist> eventArtists;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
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

    @Column(name="status")
    @Enumerated(EnumType.STRING)
    @Getter
    @Setter
    private EventStatus eventStatus = EventStatus.DRAFT;

    public Event(String name, LocalDateTime startDate, LocalDateTime endDate, Location location, Organizer organizer, String description, String imgUrl, String imgId) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.location = location;
        this.organizer = organizer;
        this.description = description;
        this.imgUrl = imgUrl;
        this.imgId = imgId;
    }

    public void addEventArtist(EventArtist eventArtist) {
        this.eventArtists.add(eventArtist);
        eventArtist.setEvent(this);
    }

    public void removeEventArtist(EventArtist eventArtist) {
        this.eventArtists.remove(eventArtist);
        eventArtist.setEvent(null);
    }

    public void addEventSeat(EventSeat eventSeat) {
        this.eventSeats.add(eventSeat);
        eventSeat.setEvent(this);
    }
    public void removeEventSeat(EventSeat eventSeat) {
        this.eventSeats.remove(eventSeat);
        eventSeat.setEvent(null);
    }

    public void addEventSeats(List<EventSeat> eventSeats) {
        for(EventSeat eventSeat : eventSeats) {
            eventSeat.setEvent(this);
        }
        this.eventSeats.addAll(eventSeats);
    }
    public void removeEventSeats(List<EventSeat> eventSeats) {
        for(EventSeat eventSeat : eventSeats) {
            eventSeat.setEvent(null);
        }
        this.eventSeats.removeAll(eventSeats);
    }
}
