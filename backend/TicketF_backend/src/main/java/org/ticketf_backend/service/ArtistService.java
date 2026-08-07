package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.ArtistDTO;
import org.ticketf_backend.model.Artist;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.request.AddArtistRequest;
import org.ticketf_backend.request.UpdateArtistRequest;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ArtistService {
    private final ArtistRepository artistRepository;

    public List<ArtistDTO> getAllArtists() {
        return artistRepository.findAll().stream().map(this::mapToDTO).toList();
    }

    public ArtistDTO getArtistById(Long artistId) {
        return artistRepository.findById(artistId)
                .map(this::mapToDTO)
                .orElseThrow(() -> new NoSuchElementException("Artist with this ID doesn't exist"));
    }

    @Transactional
    public ArtistDTO addArtist(AddArtistRequest artistRequest) {
        if (artistRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(artistRequest.getFirstName(), artistRequest.getLastName())) {
            throw new IllegalArgumentException("Artist with this name already exists.");
        }

        Artist artist = new Artist();
        artist.setFirstName(artistRequest.getFirstName());
        artist.setLastName(artistRequest.getLastName());
        artist.setBirthDate(artistRequest.getBirthDate());
        artist.setBirthplace(artistRequest.getBirthplace());
        artist.setDescription(artistRequest.getDescription());
        artist.setImgId(artistRequest.getImgId());
        artist.setImgUrl(artistRequest.getImgUrl());

        Artist savedArtist = artistRepository.save(artist);
        return mapToDTO(savedArtist);
    }

    @Transactional
    public ArtistDTO updateArtist(UpdateArtistRequest artistRequest) {
        Artist artist = artistRepository.findById(artistRequest.getArtistId())
                .orElseThrow(() -> new NoSuchElementException("Artist with this ID doesn't exist"));

        if (artistRequest.getFirstName() != null) {
            artist.setFirstName(artistRequest.getFirstName());
        }

        if (artistRequest.getLastName() != null) {
            artist.setLastName(artistRequest.getLastName());
        }

        if (artistRequest.getBirthDate() != null) {
            artist.setBirthDate(artistRequest.getBirthDate());
        }

        if (artistRequest.getBirthplace() != null) {
            artist.setBirthplace(artistRequest.getBirthplace());
        }

        if (artistRequest.getDescription() != null) {
            artist.setDescription(artistRequest.getDescription());
        }

        if (Boolean.TRUE.equals(artistRequest.getImageChanged())) {
            artist.setImgId(artistRequest.getImgId());
            artist.setImgUrl(artistRequest.getImgUrl());
        }

        return mapToDTO(artist);
    }

    private ArtistDTO mapToDTO(Artist artist) {
        return new ArtistDTO(
                artist.getArtistId(),
                artist.getFirstName(),
                artist.getLastName(),
                artist.getBirthDate(),
                artist.getBirthplace(),
                artist.getDescription(),
                artist.getImgId(),
                artist.getImgUrl()
        );
    }
}
