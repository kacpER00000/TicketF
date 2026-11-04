package org.ticketf_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.ticketf_backend.status.TicketStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="Ticket", schema = "ticketf")
@NoArgsConstructor
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="ticket_id")
    @Setter
    @Getter
    private UUID ticketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="order_id")
    @JsonIgnore
    @Setter
    @Getter
    private Order order;

    @Column(name="attendee_first_name")
    @Setter
    @Getter
    private String attendeeFirstName = null;

    @Column(name="attendee_last_name")
    @Setter
    @Getter
    private String attendeeLastName = null;

    @Column(name="attendee_birthdate")
    @Setter
    @Getter
    private LocalDate attendeeBirthdate = null;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_sector_id")
    @JsonIgnore
    @Setter
    @Getter
    private EventSector eventSector;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_seat_id")
    @JsonIgnore
    @Setter
    @Getter
    private EventSeat eventSeat;

    @Column(name="status")
    @Enumerated(EnumType.STRING)
    @Setter
    @Getter
    private TicketStatus status = TicketStatus.INVALID;

    @Column(name="is_personalized")
    @Setter
    @Getter
    private Boolean isPersonalized = false;

    @Column(name="created_at")
    @CreationTimestamp
    @Setter
    @Getter
    private LocalDateTime createdAt;

    public Ticket(Order order, EventSector eventSector) {
        this.order = order;
        this.eventSector = eventSector;
        this.eventSeat = null;
    }

    public Ticket(Order order, EventSeat eventSeat) {
        this.order = order;
        this.eventSeat = eventSeat;
        this.eventSector = null;
    }

    @PrePersist
    @PreUpdate
    private void validateLocation() {
        if (eventSeat == null && eventSector == null) {
            throw new IllegalStateException("Ticket must be assigned to either an EventSeat or an EventSector.");
        }
        if (eventSeat != null && eventSector != null) {
            throw new IllegalStateException("Ticket cannot be assigned to both an EventSeat and an EventSector.");
        }
    }
}
