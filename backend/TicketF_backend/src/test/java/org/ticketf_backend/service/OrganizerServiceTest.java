package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ticketf_backend.dto.OrganizerDTO;
import org.ticketf_backend.model.Organizer;
import org.ticketf_backend.repository.OrganizerRepository;
import org.ticketf_backend.request.UpdateOrganizerRequest;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrganizerServiceTest {

    @Mock
    private OrganizerRepository organizerRepository;

    @InjectMocks
    private OrganizerService organizerService;

    @Test
    public void shouldReturnAllOrganizers() {
        Organizer org1 = new Organizer("Org1", "Organizer One", "http://img1", "img1");
        org1.setOrganizerId(1L);
        Organizer org2 = new Organizer("Org2", "Organizer Two", "http://img2", "img2");
        org2.setOrganizerId(2L);

        when(organizerRepository.findAll()).thenReturn(List.of(org1, org2));

        List<OrganizerDTO> result = organizerService.getAllOrganizers();

        assertEquals(2, result.size());
        assertEquals("Org1", result.get(0).getShortName());
        assertEquals("Org2", result.get(1).getShortName());
    }

    @Test
    public void shouldGetOrganizerByIdSuccessfully() {
        Long organizerId = 1L;
        Organizer org = new Organizer("Org1", "Organizer One", "http://img1", "img1");
        org.setOrganizerId(organizerId);

        when(organizerRepository.findById(organizerId)).thenReturn(Optional.of(org));

        OrganizerDTO dto = organizerService.getOrganizerById(organizerId);

        assertNotNull(dto);
        assertEquals(organizerId, dto.getOrganizerId());
        assertEquals("Org1", dto.getShortName());
        assertEquals("Organizer One", dto.getFullName());
    }

    @Test
    public void shouldThrowExceptionWhenOrganizerNotFoundById() {
        Long organizerId = 99L;
        when(organizerRepository.findById(organizerId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> organizerService.getOrganizerById(organizerId));
    }

    @Test
    public void shouldUpdateOrganizerSuccessfully() {
        Long organizerId = 1L;
        Organizer existing = new Organizer("OrgOld", "Organizer Old", "http://old", "oldImg");
        existing.setOrganizerId(organizerId);

        UpdateOrganizerRequest request = new UpdateOrganizerRequest();
        request.setOrganizerId(organizerId);
        request.setNewShortName("OrgNew");
        request.setNewFullName("Organizer New");
        request.setImageChanged(true);
        request.setImgId("newImg");
        request.setImgUrl("http://new");

        when(organizerRepository.findById(organizerId)).thenReturn(Optional.of(existing));

        OrganizerDTO updated = organizerService.updateOrganizer(request);

        assertNotNull(updated);
        assertEquals(organizerId, updated.getOrganizerId());
        assertEquals("OrgNew", updated.getShortName());
        assertEquals("Organizer New", updated.getFullName());
        assertEquals("http://new", updated.getImgUrl());
        assertEquals("newImg", updated.getImgId());
    }

    @Test
    public void shouldThrowExceptionWhenUpdatingNonExistentOrganizer() {
        UpdateOrganizerRequest request = new UpdateOrganizerRequest(99L, "New", "New Full", false, null, null);
        when(organizerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> organizerService.updateOrganizer(request));
    }
}
