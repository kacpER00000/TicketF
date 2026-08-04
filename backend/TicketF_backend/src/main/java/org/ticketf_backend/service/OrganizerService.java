package org.ticketf_backend.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ticketf_backend.dto.OrganizerDTO;
import org.ticketf_backend.model.Organizer;
import org.ticketf_backend.repository.OrganizerRepository;
import org.ticketf_backend.request.AddOrganizerRequest;
import org.ticketf_backend.request.UpdateOrganizerRequest;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class OrganizerService {
    private final OrganizerRepository organizerRepository;
    public List<OrganizerDTO> getAllOrganizers(){
        return organizerRepository.findAll().stream().map(this::mapToDTO).toList();
    }

    public OrganizerDTO getOrganizerById(Long organizerId){
        return this.organizerRepository.findById(organizerId).map(this::mapToDTO).orElseThrow(() -> new NoSuchElementException("Organizer with this ID doesn't exists"));
    }

    @Transactional
    public OrganizerDTO addOrganizer(AddOrganizerRequest organizerRequest){
        if(organizerRepository.existsByShortNameOrFullNameIgnoreCase(organizerRequest.getShortName(), organizerRequest.getFullName())){
            throw new IllegalArgumentException("Organizer with this name already exists.");
        }
        Organizer organizer = new Organizer(organizerRequest.getShortName(), organizerRequest.getFullName(), organizerRequest.getImgUrl(), organizerRequest.getImgId());
        Organizer savedOrganizer = organizerRepository.save(organizer);
        return mapToDTO(savedOrganizer);
    }

    @Transactional
    public OrganizerDTO updateOrganizer(UpdateOrganizerRequest organizerRequest){
        Organizer organizer = organizerRepository.findById(organizerRequest.getOrganizerId()).orElseThrow(() -> new NoSuchElementException("Organizer with this id don't exist"));
        if(organizerRequest.getNewShortName() != null){
            organizer.setShortName(organizerRequest.getNewShortName());
        }
        if(organizerRequest.getNewFullName() != null){
            organizer.setFullName(organizerRequest.getNewFullName());
        }
        if(Boolean.TRUE.equals(organizerRequest.getImageChanged())){
            organizer.setImgId(organizerRequest.getImgId());
            organizer.setImgUrl(organizerRequest.getImgUrl());
        }
        return mapToDTO(organizer);
    }


    private OrganizerDTO mapToDTO(Organizer organizer){
        return new OrganizerDTO(organizer.getOrganizerId(), organizer.getShortName(),organizer.getFullName(),organizer.getImgId(),organizer.getImgUrl());
    }
}
