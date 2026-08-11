package org.ticketf_backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.status.EventStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    @EntityGraph(attributePaths = {"location.city","organizer.user"})
    Page<Event> findAllByEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(EventStatus eventStatus, LocalDateTime startDate, Pageable pageable);

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    Page<Event> findByLocation_LocationIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
            Long location_locationId, EventStatus eventStatus, LocalDateTime startDate, Pageable pageable
    );

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    Page<Event> findByOrganizer_OrganizerIdAndEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
            Long organizer_organizerId, EventStatus eventStatus, LocalDateTime startDate, Pageable pageable
    );

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    Page<Event> findByOrganizer_OrganizerIdAndStartDateGreaterThanEqualOrderByStartDateAsc(
            Long organizer_organizerId, LocalDateTime startDate, Pageable pageable
    );

    boolean existsByName(String name);
}
