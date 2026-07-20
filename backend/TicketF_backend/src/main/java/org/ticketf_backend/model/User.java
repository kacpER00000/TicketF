package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name="user",schema = "ticketf")
@NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="user_id")
    @Setter
    @Getter
    private UUID userId;
    @Column(name="email")
    @Setter
    @Getter
    private String email;
    @Column(name="password")
    @Setter
    @Getter
    private String password;
    @Column(name="first_name")
    @Setter
    @Getter
    private String firstName;
    @Column(name="last_name")
    @Setter
    @Getter
    private String lastName;
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "user")
    @JsonIgnore
    @Getter
    private List<Order> orders;
    
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "owner")
    @JsonIgnore
    @Getter
    private List<Ticket> tickets;

    public User(String email, String password, String firstName, String lastName) {
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
    }
    public void addOrder(Order order) {
        this.orders.add(order);
        order.setUser(this);
    }
    public void removeOrder(Order order) {
        this.orders.remove(order);
        order.setUser(null);
    }
    public void addTicket(Ticket ticket) {
        this.tickets.add(ticket);
        ticket.setOwner(this);
    }
    public void removeTicket(Ticket ticket) {
        this.tickets.remove(ticket);
        ticket.setOwner(null);
    }
}
