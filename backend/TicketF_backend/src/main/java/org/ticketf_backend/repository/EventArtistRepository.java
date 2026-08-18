package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.ticketf_backend.model.EventArtist;

import java.util.Optional;

public interface EventArtistRepository extends JpaRepository<EventArtist, Long> {
    boolean existsByEvent_EventIdAndArtist_ArtistId(Long eventId, Long artistId);
    @EntityGraph(attributePaths = {"artist","event"})
    Optional<EventArtist> findByEvent_EventIdAndArtist_ArtistId(Long eventId, Long artistId);
    Long countAllByEvent_EventId(Long eventId);
}
