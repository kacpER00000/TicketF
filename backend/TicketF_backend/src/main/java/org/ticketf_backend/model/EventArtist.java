package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="Event_Artist", schema = "ticketf")
@NoArgsConstructor
public class EventArtist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id")
    @Setter
    @Getter
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="event_id")
    @JsonIgnore
    @Setter
    @Getter
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="artist_id")
    @JsonIgnore
    @Setter
    @Getter
    private Artist artist;

    public EventArtist(Event event, Artist artist) {
        this.event = event;
        this.artist = artist;
    }
}
