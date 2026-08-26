package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ticketf_backend.dto.ArtistDTO;
import org.ticketf_backend.model.*;
import org.ticketf_backend.repository.ArtistRepository;
import org.ticketf_backend.request.AddArtistRequest;
import org.ticketf_backend.request.UpdateArtistRequest;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ArtistServiceTest {
    @Mock
    private ArtistRepository artistRepository;
    @InjectMocks
    private ArtistService artistService;

    @Test
    public void shouldSuccessfullyFindById(){
        Long artistId = 1L;
        Artist artist = new Artist();
        artist.setArtistId(artistId);
        when(artistRepository.findById(artistId)).thenReturn(Optional.of(artist));
        ArtistDTO artistDTO = artistService.getArtistById(artistId);
        assertEquals(artistId, artistDTO.getArtistId());
    }

    @Test
    public void shouldNotFindById(){
        Long artistId = 1L;
        when(artistRepository.findById(artistId)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class,  () -> artistService.getArtistById(artistId));
    }

    @Test
    public void shouldSuccessfullyAddArtist(){
        AddArtistRequest addArtistRequest = new AddArtistRequest(
                "John",
                "Smith",
                LocalDate.of(1970,1,1),
                "New York City",
                "This is artist.",
                null,
                null
        );
        Artist artist = new Artist();
        artist.setArtistId(1L);
        artist.setFirstName("John");
        artist.setLastName("Smith");
        artist.setBirthplace("New York City");
        artist.setBirthDate(LocalDate.of(1970,1,1));
        artist.setDescription("This is artist.");
        when(artistRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(artist.getFirstName(),artist.getLastName())).thenReturn(false);
        ArgumentCaptor<Artist> artistCaptor = ArgumentCaptor.forClass(Artist.class);
        when(artistRepository.save(any(Artist.class))).thenReturn(artist);
        ArtistDTO newArtist = artistService.addArtist(addArtistRequest);
        verify(artistRepository).save(artistCaptor.capture());
        assertEquals(artist.getArtistId(), newArtist.getArtistId());
        assertEquals(artist.getFirstName(), newArtist.getFirstName());
        assertEquals(artist.getLastName(), newArtist.getLastName());
        assertEquals(artist.getBirthDate(), newArtist.getBirthDate());
        assertEquals(artist.getDescription(), newArtist.getDescription());
        assertEquals(artist.getBirthplace(), newArtist.getBirthplace());
        verify(artistRepository, times((1))).save(any(Artist.class));
    }

    @Test
    public void shouldNotAddArtist(){
        AddArtistRequest addArtistRequest = new AddArtistRequest(
                "John",
                "Smith",
                LocalDate.of(1970,1,1),
                "New York City",
                "This is artist.",
                null,
                null
        );
        when(artistRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(addArtistRequest.getFirstName(),addArtistRequest.getLastName())).thenReturn(true);
        assertThrows(IllegalArgumentException.class,  () -> artistService.addArtist(addArtistRequest));
        verify(artistRepository, never()).save(any(Artist.class));
    }

    @Test
    public void shouldNotUpdateArtist(){
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest();
        updateArtistRequest.setArtistId(1L);
        when(artistRepository.findById(updateArtistRequest.getArtistId())).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class,  () -> artistService.updateArtist(updateArtistRequest));
    }

    @Test
    public void shouldUpdateArtistAllInfo(){
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest(
                1L,
                "John",
                "Smith",
                LocalDate.of(1970,1,1),
                "New York City",
                "This is updated artist.",
                true,
                "https://example.com/asfsd23v1r",
                "asfddfgdfg"
        );
        Artist artist = new Artist(
                "Joe",
                "Joes",
                LocalDate.of(1990,1,1),
                "New Jersey",
                "This is artist"
        );
        artist.setArtistId(1L);
        artist.setImgId(null);
        artist.setImgUrl(null);
        when(artistRepository.findById(updateArtistRequest.getArtistId())).thenReturn(Optional.of(artist));
        ArtistDTO updatedArtist =  artistService.updateArtist(updateArtistRequest);
        assertEquals(updateArtistRequest.getArtistId(), updatedArtist.getArtistId());
        assertEquals(updateArtistRequest.getFirstName(), updatedArtist.getFirstName());
        assertEquals(updateArtistRequest.getLastName(), updatedArtist.getLastName());
        assertEquals(updateArtistRequest.getBirthDate(), updatedArtist.getBirthDate());
        assertEquals(updateArtistRequest.getDescription(), updatedArtist.getDescription());
        assertEquals(updateArtistRequest.getBirthplace(), updatedArtist.getBirthplace());
        assertEquals(updateArtistRequest.getImgUrl(), updatedArtist.getImgUrl());
        assertEquals(updateArtistRequest.getImgId(), updatedArtist.getImgId());

    }

    @Test
    public void shouldUpdateArtistOneInfo(){
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest(
                1L,
                null,
                null,
                null,
                null,
                "This is updated artist.",
                false,
                null,
                null
        );
        Artist artist = new Artist(
                "Joe",
                "Joes",
                LocalDate.of(1990,1,1),
                "New Jersey",
                "This is artist"
        );
        artist.setArtistId(1L);
        artist.setImgId(null);
        artist.setImgUrl(null);
        when(artistRepository.findById(updateArtistRequest.getArtistId())).thenReturn(Optional.of(artist));
        ArtistDTO updatedArtist =  artistService.updateArtist(updateArtistRequest);
        assertEquals(updatedArtist.getFirstName(), artist.getFirstName());
        assertEquals(updatedArtist.getLastName(), artist.getLastName());
        assertEquals(updatedArtist.getBirthDate(), artist.getBirthDate());
        assertEquals(updateArtistRequest.getDescription(), updatedArtist.getDescription());
        assertEquals(updatedArtist.getBirthplace(), artist.getBirthplace());
        assertEquals(updatedArtist.getImgUrl(), artist.getImgUrl());
        assertEquals(updatedArtist.getImgId(), artist.getImgId());
    }

    @Test
    public void shouldCorrectlyMapArtistAndEventsToDTO() {
        Long artistId = 1L;
        Artist artist = new Artist("John", "Doe", LocalDate.of(1980, 1, 1), "Warsaw", "Desc");
        artist.setArtistId(artistId);
        artist.setImgId("img1");
        artist.setImgUrl("http://img1");

        City city = new City("00-001", "Warsaw");
        org.springframework.test.util.ReflectionTestUtils.setField(city, "cityId", 10L);

        Location location = new Location(city, "Main St", "Arena", "http://loc", "loc1");
        location.setLocationId(20L);

        Event event = new Event("Rock Fest", java.time.LocalDateTime.now(), java.time.LocalDateTime.now().plusDays(1), location, null, "Rock festival", "http://event", "event1");
        event.setEventId(30L);
        event.setEventStatus(org.ticketf_backend.status.EventStatus.PUBLISHED);

        EventArtist eventArtist = new EventArtist(event, artist);
        org.springframework.test.util.ReflectionTestUtils.setField(artist, "eventArtists", java.util.List.of(eventArtist));

        when(artistRepository.findById(artistId)).thenReturn(Optional.of(artist));

        ArtistDTO artistDTO = artistService.getArtistById(artistId);

        assertNotNull(artistDTO);
        assertEquals(artistId, artistDTO.getArtistId());
        assertEquals("John", artistDTO.getFirstName());
        assertEquals("Doe", artistDTO.getLastName());
        assertEquals(1, artistDTO.getEvents().size());

        var eventSummary = artistDTO.getEvents().get(0);
        assertEquals(30L, eventSummary.getEventId());
        assertEquals("Rock Fest", eventSummary.getName());
        assertEquals("Arena", eventSummary.getLocationSummary().getName());
        assertEquals("Warsaw", eventSummary.getLocationSummary().getCity().getCityName());
    }
}

