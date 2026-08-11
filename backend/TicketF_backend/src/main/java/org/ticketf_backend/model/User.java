package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name="user",schema = "ticketf")
@NoArgsConstructor
@Getter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="user_id")
    @Setter
    private UUID userId;
    @Column(name="email")
    @Setter
    private String email;
    @Column(name="password")
    @Setter
    private String password;
    @Column(name="first_name")
    @Setter
    private String firstName;
    @Column(name="last_name")
    @Setter
    private String lastName;
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "user")
    @JsonIgnore
    private List<Order> orders;
    
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "owner")
    @JsonIgnore
    private List<Ticket> tickets;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            schema = "ticketf",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @JsonIgnore
    private Set<Role> roles = new HashSet<>();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    @Getter
    @Setter
    private Organizer organizerProfile;

    public void addRole(Role role) {
        this.roles.add(role);
    }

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
