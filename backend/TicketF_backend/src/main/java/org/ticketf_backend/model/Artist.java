package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name="Artist", schema = "ticketf")
@Data
@NoArgsConstructor
public class Artist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="artist_id")
    @Setter
    @Getter
    private Long artistId;

    @Column(name="first_name")
    @Setter
    @Getter
    private String firstName;

    @Column(name="last_name")
    @Setter
    @Getter
    private String lastName;

    @Column(name="birth_date")
    @Setter
    @Getter
    private LocalDate birthDate;

    @Column(name="birthplace")
    @Setter
    @Getter
    private String birthplace;

    @Column(name="description")
    @Setter
    @Getter
    private String description;

    @ManyToMany(mappedBy = "artists", fetch = FetchType.LAZY)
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

    Artist(String firstName, String lastName, LocalDate birthDate, String birthplace, String description) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.birthplace = birthplace;
        this.description = description;
    }
}
