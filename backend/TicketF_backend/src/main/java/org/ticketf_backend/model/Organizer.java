package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name="Organizer", schema = "ticketf")
@NoArgsConstructor
public class Organizer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="organizer_id")
    @Setter
    @Getter
    private Long organizerId;

    @Column(name="short_name")
    @Setter
    @Getter
    private String shortName;

    @Column(name="full_name")
    @Setter
    @Getter
    private String fullName;

    @OneToMany(mappedBy = "organizer", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    @Getter
    private List<Event> events;

    @Column(name="img_url")
    @Getter
    @Setter
    private String imgUrl;
    @Column(name="img_id")
    @Getter
    @Setter
    private String imgId;

    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "user_id", unique = true)
    @Getter
    @Setter
    private User user;

    public Organizer(String shortName, String fullName, String imgUrl, String imgId) {
        this.shortName = shortName;
        this.fullName = fullName;
        this.imgId = imgId;
        this.imgUrl = imgUrl;
    }

    public void addEvent(Event event) {
        this.events.add(event);
        event.setOrganizer(this);
    }

    public void removeEvent(Event event) {
        this.events.remove(event);
        event.setOrganizer(null);
    }

}
