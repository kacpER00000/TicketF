package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.request.AddEventRequest;
import org.ticketf_backend.request.UpdateEventRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.EventService;
import org.ticketf_backend.service.JwtService;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
@Import(SecurityConfig.class)
public class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private OAuth2SuccessHandler oAuth2SuccessHandler;

    @MockitoBean
    private HttpCookieOAuth2AuthorizationRequestRepository cookieAuthorizationRepository;

    @MockitoBean
    private CustomAuthenticationEntryPoint authenticationEntryPoint;

    private CustomUserDetails organizerUserDetails;
    private UUID organizerUserId;

    @BeforeEach
    public void setup() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest request = invocation.getArgument(0);
            HttpServletResponse response = invocation.getArgument(1);
            FilterChain filterChain = invocation.getArgument(2);
            filterChain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        organizerUserId = UUID.randomUUID();
        User userEntity = new User("org@example.com", "pass", "Org", "User");
        userEntity.setUserId(organizerUserId);
        userEntity.addRole(new Role("ROLE_ORGANIZER"));
        organizerUserDetails = new CustomUserDetails(userEntity);
    }

    @Test
    public void shouldGetLatestEvents() throws Exception {
        EventDTO eventDTO = new EventDTO();
        eventDTO.setEventId(1L);
        eventDTO.setName("Music Festival");

        when(eventService.getLatestEvents(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(eventDTO)));

        mockMvc.perform(get("/api/events")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Music Festival"));
    }

    @Test
    public void shouldGetEventById() throws Exception {
        EventDTO eventDTO = new EventDTO();
        eventDTO.setEventId(1L);
        eventDTO.setName("Music Festival");

        when(eventService.getEventById(1L)).thenReturn(eventDTO);

        mockMvc.perform(get("/api/events/{eventId}", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Music Festival"));
    }

    @Test
    public void shouldNotGetEventByIdNotFound() throws Exception {
        when(eventService.getEventById(99L)).thenThrow(new NoSuchElementException());

        mockMvc.perform(get("/api/events/{eventId}", 99L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldAddEventWhenOrganizer() throws Exception {
        AddEventRequest request = new AddEventRequest();
        request.setName("Concert");
        request.setDescription("Live Concert");
        request.setLocationId(1L);
        request.setOrganizerId(2L);
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setEndDate(LocalDateTime.now().plusDays(2));

        EventDTO eventDTO = new EventDTO();
        eventDTO.setEventId(10L);
        eventDTO.setName("Concert");

        when(eventService.addEvent(any(AddEventRequest.class))).thenReturn(eventDTO);

        mockMvc.perform(post("/api/events")
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Concert"));
    }

    @Test
    public void shouldNotAddEventWhenUser() throws Exception {
        AddEventRequest request = new AddEventRequest();
        request.setName("Concert");
        request.setDescription("Live Concert");
        request.setLocationId(1L);
        request.setOrganizerId(2L);
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setEndDate(LocalDateTime.now().plusDays(2));

        mockMvc.perform(post("/api/events")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void shouldDraftEvent() throws Exception {
        doNothing().when(eventService).draftEvent(1L, organizerUserId);

        mockMvc.perform(post("/api/events/{eventId}/draft", 1L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());

        verify(eventService, times(1)).draftEvent(1L, organizerUserId);
    }

    @Test
    public void shouldPublishEvent() throws Exception {
        doNothing().when(eventService).publishEvent(1L, organizerUserId);

        mockMvc.perform(post("/api/events/{eventId}/publish", 1L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());

        verify(eventService, times(1)).publishEvent(1L, organizerUserId);
    }

    @Test
    public void shouldUpdateEventWithImageChange() throws Exception {
        UpdateEventRequest request = new UpdateEventRequest();
        request.setEventId(1L);
        request.setName("Updated Concert");
        request.setImageChanged(true);

        EventDTO existingEvent = new EventDTO();
        existingEvent.setEventId(1L);
        existingEvent.setImgId("old_img_id");

        EventDTO updatedEvent = new EventDTO();
        updatedEvent.setEventId(1L);
        updatedEvent.setName("Updated Concert");

        when(eventService.getEventById(1L)).thenReturn(existingEvent);
        when(eventService.updateEvent(any(UpdateEventRequest.class), eq(organizerUserId))).thenReturn(updatedEvent);

        mockMvc.perform(patch("/api/events")
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Concert"));

        verify(cloudinaryService, times(1)).deleteImage("old_img_id");
    }

    @Test
    public void shouldCancelEvent() throws Exception {
        doNothing().when(eventService).cancelEvent(1L, organizerUserId);

        mockMvc.perform(delete("/api/events/{eventId}", 1L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isNoContent());

        verify(eventService, times(1)).cancelEvent(1L, organizerUserId);
    }

    @Test
    public void shouldAddArtistToEvent() throws Exception {
        EventDTO eventDTO = new EventDTO();
        eventDTO.setEventId(1L);

        when(eventService.addArtistToEvent(1L, 5L, organizerUserId)).thenReturn(eventDTO);

        mockMvc.perform(post("/api/events/{eventId}/artists/{artistId}", 1L, 5L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());
    }

    @Test
    public void shouldRemoveArtistFromEvent() throws Exception {
        EventDTO eventDTO = new EventDTO();
        eventDTO.setEventId(1L);

        when(eventService.deleteArtistFromEvent(1L, 5L, organizerUserId)).thenReturn(eventDTO);

        mockMvc.perform(delete("/api/events/{eventId}/artists/{artistId}", 1L, 5L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());
    }
}
