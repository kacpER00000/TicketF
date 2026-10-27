package org.ticketf_backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Event;
import org.ticketf_backend.model.Location;
import org.ticketf_backend.status.EventStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    @EntityGraph(attributePaths = {"eventArtists.artist", "organizer.user", "location.city"})
    Optional<Event> findById(Long eventId);

    @EntityGraph(attributePaths = {"eventArtists.artist", "organizer.user", "location.city"})
    @Query("SELECT e FROM Event e WHERE e.eventId IN :eventIds AND e.eventStatus = EventStatus.PUBLISHED")
    List<Event> findAllByEventIdIn(List<Long> eventIds);

    @EntityGraph(attributePaths = {"location.city","organizer.user"})
    Page<Event> findAllByEventStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(EventStatus eventStatus, LocalDateTime startDate, Pageable pageable);

    @EntityGraph(attributePaths = {"location.city"})
    Page<Event> findAllByLocation_City_CityIdAndEventStatusOrderByStartDateAsc(Long cityId, EventStatus eventStatus,Pageable pageable);

    @EntityGraph(attributePaths = {"location.city"})
    Page<Event> findAllByLocation_LocationIdAndEventStatusOrderByStartDateAsc(Long locationId, EventStatus eventStatus,Pageable pageable);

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

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    List<Event> findTop3ByNameContainingIgnoreCase(String name);

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    Page<Event> findByNameContainingIgnoreCase(String name, Pageable pageable);

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    List<Event> findTop3ByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
            String name, LocalDateTime startDate, LocalDateTime endDate);

    @EntityGraph(attributePaths = {"location.city", "organizer.user"})
    Page<Event> findByNameContainingIgnoreCaseAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
            String name, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);

    boolean existsByName(String name);

    @Modifying
    @Query("UPDATE Event e SET e.eventStatus = 'ARCHIVED' WHERE e.endDate < :thresholdDate AND e.eventStatus = 'PUBLISHED'")
    int archiveOldEvents(@Param("thresholdDate") LocalDateTime thresholdDate);

    @EntityGraph(attributePaths = {"location.city", "eventSectors"})
    List<Event> findByEndDateBefore(LocalDateTime endDateAfter);
}
