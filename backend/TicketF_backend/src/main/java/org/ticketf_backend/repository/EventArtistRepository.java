package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.ticketf_backend.model.EventArtist;

public interface EventArtistRepository extends JpaRepository<EventArtist, Integer> {
}
