package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.Artist;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArtistRepository extends JpaRepository<Artist, Long> {
    @EntityGraph(attributePaths = {"eventArtists.event.location.city"})
    Optional<Artist> findById(Long artistId);

    @EntityGraph(attributePaths = {"eventArtists.event.location.city"})
    List<Artist> findAllByArtistIdIn(List<Long> artistIds);
    boolean existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(String firstName, String lastName);
}
