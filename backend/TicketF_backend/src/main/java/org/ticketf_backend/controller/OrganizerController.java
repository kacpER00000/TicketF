package org.ticketf_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.dto.OrganizerDTO;
import org.ticketf_backend.request.AddOrganizerRequest;
import org.ticketf_backend.request.UpdateOrganizerRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.OrganizerService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/organizer")
public class OrganizerController {
    private final OrganizerService organizerService;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public ResponseEntity<List<OrganizerDTO>> getAllOrganizers(){
        return ResponseEntity.ok(organizerService.getAllOrganizers());
    }

    @GetMapping("/{organizerID}")
    public ResponseEntity<OrganizerDTO> getOrganizer(@PathVariable Long organizerID){
        return ResponseEntity.ok(organizerService.getOrganizerById(organizerID));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<OrganizerDTO> addOrganizer(@RequestBody @Valid AddOrganizerRequest organizerRequest){
        return ResponseEntity.ok(organizerService.addOrganizer(organizerRequest));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<OrganizerDTO> updateOrganizer(@RequestBody @Valid UpdateOrganizerRequest organizerRequest){
        if(Boolean.TRUE.equals(organizerRequest.getImageChanged())){
            OrganizerDTO organizer = organizerService.getOrganizerById(organizerRequest.getOrganizerId());
            String imgId = organizer.getImgId();
            if(imgId != null) {
                cloudinaryService.deleteImage(imgId);
            }
        }
        return ResponseEntity.ok(organizerService.updateOrganizer(organizerRequest));
    }
}
