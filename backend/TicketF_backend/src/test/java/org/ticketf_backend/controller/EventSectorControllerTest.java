package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.dto.EventSectorDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.request.CreateEventConfigurationRequest;
import org.ticketf_backend.request.RemoveEventSeatsRequest;
import org.ticketf_backend.request.SectorConfigurationRequest;
import org.ticketf_backend.request.SectorUpdateRequest;
import org.ticketf_backend.service.EventSectorService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.status.EventSeatStatus;
import org.ticketf_backend.status.SectorType;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventSectorController.class)
@Import(SecurityConfig.class)
public class EventSectorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EventSectorService eventSectorService;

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
    private CustomUserDetails regularUserDetails;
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
        User organizerEntity = new User("org@example.com", "pass", "Org", "User");
        organizerEntity.setUserId(organizerUserId);
        organizerEntity.addRole(new Role("ROLE_ORGANIZER"));
        organizerUserDetails = new CustomUserDetails(organizerEntity);

        User regularEntity = new User("user@example.com", "pass", "Reg", "User");
        regularEntity.setUserId(UUID.randomUUID());
        regularEntity.addRole(new Role("ROLE_USER"));
        regularUserDetails = new CustomUserDetails(regularEntity);
    }

    private EventSectorDTO seatedSectorDTO() {
        EventSeatDTO seatDTO = new EventSeatDTO(10L, EventSeatStatus.FREE, 1, 1);
        return new EventSectorDTO(5L, "Sector A", BigDecimal.valueOf(100), SectorType.SEATED, 1, 1, List.of(seatDTO));
    }

    private SectorConfigurationRequest standingConfig() {
        SectorConfigurationRequest config = new SectorConfigurationRequest();
        config.setSectorId(2L);
        config.setSectorType(SectorType.STANDING);
        config.setTotalCapacity(300);
        config.setPrice(BigDecimal.valueOf(80));
        return config;
    }

    private CreateEventConfigurationRequest configurationRequest(SectorConfigurationRequest... configs) {
        CreateEventConfigurationRequest request = new CreateEventConfigurationRequest();
        request.setSectorConfigurations(List.of(configs));
        return request;
    }

    private SectorUpdateRequest updateRequest() {
        SectorUpdateRequest request = new SectorUpdateRequest();
        request.setEventSectorId(5L);
        request.setNewPrice(BigDecimal.valueOf(200));
        request.setNewTotalCapacity(400);
        return request;
    }

    private RemoveEventSeatsRequest removeRequest() {
        RemoveEventSeatsRequest request = new RemoveEventSeatsRequest();
        request.setEventSectorId(5L);
        request.setSeatIdsToRemove(List.of(10L, 11L));
        return request;
    }

    // ---------- GET /{eventId}/seats ----------

    @Test
    public void shouldGetSeatsByEventId() throws Exception {
        when(eventSectorService.getSeatsByEventId(1L)).thenReturn(List.of(seatedSectorDTO()));

        mockMvc.perform(get("/api/events/{eventId}/seats", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sectorId").value(5L))
                .andExpect(jsonPath("$[0].sectorName").value("Sector A"))
                .andExpect(jsonPath("$[0].sectorType").value("SEATED"))
                .andExpect(jsonPath("$[0].seats[0].eventSeatId").value(10L))
                .andExpect(jsonPath("$[0].seats[0].status").value("FREE"));
    }

    // ---------- POST /{eventId}/event-configuration ----------

    @Test
    public void shouldAddEventConfigurationWhenOrganizer() throws Exception {
        when(eventSectorService.addConfigurationToEvent(eq(organizerUserId), eq(1L), any()))
                .thenReturn(List.of(seatedSectorDTO()));

        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(standingConfig()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].sectorId").value(5L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SectorConfigurationRequest>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventSectorService).addConfigurationToEvent(eq(organizerUserId), eq(1L), captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(2L, captor.getValue().get(0).getSectorId());
        assertEquals(300, captor.getValue().get(0).getTotalCapacity());
    }

    @Test
    public void shouldReturnForbiddenWhenNonOrganizerAddsConfiguration() throws Exception {
        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(regularUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(standingConfig()))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenConfigurationListEmpty() throws Exception {
        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest())))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenConfigurationBodyMissing() throws Exception {
        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenSectorConfigurationInvalid() throws Exception {
        SectorConfigurationRequest invalid = standingConfig();
        invalid.setPrice(null);
        invalid.setSectorType(null);

        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(invalid))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenServiceRejectsConfiguration() throws Exception {
        when(eventSectorService.addConfigurationToEvent(eq(organizerUserId), eq(1L), any()))
                .thenThrow(new IllegalArgumentException("Sector ID 2 is already configured for this event"));

        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(standingConfig()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sector ID 2 is already configured for this event"));
    }

    @Test
    public void shouldReturnNotFoundWhenEventDoesNotExistOnAddConfiguration() throws Exception {
        when(eventSectorService.addConfigurationToEvent(eq(organizerUserId), eq(1L), any()))
                .thenThrow(new NoSuchElementException("Event with this ID does not exist"));

        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(standingConfig()))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldReturnForbiddenWhenServiceDeniesAccessOnAddConfiguration() throws Exception {
        when(eventSectorService.addConfigurationToEvent(eq(organizerUserId), eq(1L), any()))
                .thenThrow(new AccessDeniedException("You do not have permission to edit this event"));

        mockMvc.perform(post("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configurationRequest(standingConfig()))))
                .andExpect(status().isForbidden());
    }

    // ---------- PATCH /{eventId}/event-configuration ----------

    @Test
    public void shouldUpdateEventConfigurationWhenOrganizer() throws Exception {
        when(eventSectorService.updateSectorConfigurations(eq(organizerUserId), eq(1L), any()))
                .thenReturn(List.of(seatedSectorDTO()));

        mockMvc.perform(patch("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(updateRequest()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sectorId").value(5L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SectorUpdateRequest>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventSectorService).updateSectorConfigurations(eq(organizerUserId), eq(1L), captor.capture());
        assertEquals(5L, captor.getValue().get(0).getEventSectorId());
        assertEquals(BigDecimal.valueOf(200), captor.getValue().get(0).getNewPrice());
        assertEquals(400, captor.getValue().get(0).getNewTotalCapacity());
    }

    @Test
    public void shouldReturnForbiddenWhenNonOrganizerUpdatesConfiguration() throws Exception {
        mockMvc.perform(patch("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(regularUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(updateRequest()))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenServiceRejectsUpdate() throws Exception {
        when(eventSectorService.updateSectorConfigurations(eq(organizerUserId), eq(1L), any()))
                .thenThrow(new IllegalArgumentException("Cannot reduce capacity below the number of already sold tickets."));

        mockMvc.perform(patch("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(updateRequest()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void shouldReturnBadRequestWhenUpdateBodyIsNotAList() throws Exception {
        mockMvc.perform(patch("/api/events/{eventId}/event-configuration", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventSectorService);
    }

    // ---------- DELETE /{eventId}/seats ----------

    @Test
    public void shouldRemoveEventSeatsWhenOrganizer() throws Exception {
        mockMvc.perform(delete("/api/events/{eventId}/seats", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(removeRequest())))
                .andExpect(status().isNoContent());

        ArgumentCaptor<RemoveEventSeatsRequest> captor = ArgumentCaptor.forClass(RemoveEventSeatsRequest.class);
        verify(eventSectorService).removeEventSeats(eq(organizerUserId), eq(1L), captor.capture());
        assertEquals(5L, captor.getValue().getEventSectorId());
        assertEquals(List.of(10L, 11L), captor.getValue().getSeatIdsToRemove());
    }

    @Test
    public void shouldReturnForbiddenWhenNonOrganizerRemovesSeats() throws Exception {
        mockMvc.perform(delete("/api/events/{eventId}/seats", 1L)
                        .with(user(regularUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(removeRequest())))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenRemoveRequestInvalid() throws Exception {
        RemoveEventSeatsRequest invalid = new RemoveEventSeatsRequest();
        invalid.setSeatIdsToRemove(List.of());

        mockMvc.perform(delete("/api/events/{eventId}/seats", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventSectorService);
    }

    @Test
    public void shouldReturnBadRequestWhenSeatsCannotBeRemoved() throws Exception {
        doThrow(new IllegalStateException("Cannot delete seats that are already booked, sold, or currently locked in someone's cart."))
                .when(eventSectorService).removeEventSeats(eq(organizerUserId), eq(1L), any(RemoveEventSeatsRequest.class));

        mockMvc.perform(delete("/api/events/{eventId}/seats", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(removeRequest())))
                .andExpect(status().isBadRequest());
    }
}
