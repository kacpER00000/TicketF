package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="city", schema="ticketf")
@NoArgsConstructor
@Getter
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="city_id")
    private Long cityId;

    @Column(name="city_code")
    @Setter
    private String cityCode;
    @Column(name="city_name")
    @Setter
    private String cityName;

    @Column(name="img_url")
    @Setter
    private String imgUrl;

    @Column(name="img_id")
    @Setter
    private String imgId;

    @Column
    @Setter
    private String description;

    @OneToMany(mappedBy = "city", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Location> locations = new ArrayList<>();

    public City(String cityCode, String cityName){
        this.cityCode = cityCode;
        this.cityName = cityName;
    }

    public void addLocation(Location location){
        this.locations.add(location);
        location.setCity(this);
    }

    public void removeLocation(Location location){
        this.locations.remove(location);
        location.setCity(null);
    }
}
