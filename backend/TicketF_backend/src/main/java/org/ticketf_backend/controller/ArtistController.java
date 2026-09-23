package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.ArtistDTO;
import org.ticketf_backend.request.AddArtistRequest;
import org.ticketf_backend.request.UpdateArtistRequest;
import org.ticketf_backend.service.ArtistService;
import org.ticketf_backend.service.CloudinaryService;

import java.util.List;

@RestController
@RequestMapping("/api/artists")
@RequiredArgsConstructor
public class ArtistController {
    private final ArtistService artistService;
    private final CloudinaryService cloudinaryService;

    @GetMapping("/{artistId}")
    public ResponseEntity<ArtistDTO> getArtist(@PathVariable Long artistId) {
        return ResponseEntity.ok(artistService.getArtistById(artistId));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<ArtistDTO>> getRecommendations() {
        return ResponseEntity.ok(artistService.getTheMostPopularArtists());
    }


    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ArtistDTO> addArtist(@RequestBody @Valid AddArtistRequest artistRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(artistService.addArtist(artistRequest));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<ArtistDTO> updateArtist(@RequestBody @Valid UpdateArtistRequest artistRequest) {
        if (Boolean.TRUE.equals(artistRequest.getImageChanged())) {
            ArtistDTO artist = artistService.getArtistById(artistRequest.getArtistId());
            String imgId = artist.getImgId();
            if (imgId != null) {
                cloudinaryService.deleteImage(imgId);
            }
        }
        return ResponseEntity.ok(artistService.updateArtist(artistRequest));
    }
}
