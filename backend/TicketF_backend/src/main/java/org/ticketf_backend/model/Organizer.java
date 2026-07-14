package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name="Organizer", schema = "ticketf")
@Data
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

    Organizer(String shortName, String fullName) {
        this.shortName = shortName;
        this.fullName = fullName;
    }
}
