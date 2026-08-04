package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Organizer;

@Repository
public interface OrganizerRepository extends JpaRepository<Organizer, Long> {
    boolean existsByShortNameOrFullNameIgnoreCase(String shortName, String fullName);
}
