package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.EventSeatDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.request.AddAllSeatsToEvent;
import org.ticketf_backend.request.AddSeatsBySeatNumbersToEvent;
import org.ticketf_backend.request.AddSeatsBySectorAndRowNumberToEvent;
import org.ticketf_backend.request.AddSeatsBySectorToEvent;
import org.ticketf_backend.service.EventSeatService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.status.EventSeatStatus;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventSeatController.class)
@Import(SecurityConfig.class)
public class EventSeatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EventSeatService eventSeatService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private OAuth2SuccessHandler oAuth2SuccessHandler;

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
    public void shouldGetSeatsByEventId() throws Exception {
        EventSeatDTO seatDTO = new EventSeatDTO(10L, EventSeatStatus.FREE, BigDecimal.valueOf(100.0), "A", 1, 1);

        when(eventSeatService.getSeatsByEventId(1L)).thenReturn(List.of(seatDTO));

        mockMvc.perform(get("/api/events/{eventId}/seats", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventSeatId").value(10L));
    }

    @Test
    public void shouldAddAllSeatsWhenOrganizer() throws Exception {
        AddAllSeatsToEvent request = new AddAllSeatsToEvent();
        request.setPrice(BigDecimal.valueOf(150.0));

        EventSeatDTO seatDTO = new EventSeatDTO(10L, EventSeatStatus.FREE, BigDecimal.valueOf(150.0), "A", 1, 1);

        when(eventSeatService.addAllSeats(eq(1L), any(AddAllSeatsToEvent.class), eq(organizerUserId)))
                .thenReturn(List.of(seatDTO));

        mockMvc.perform(post("/api/events/{eventId}/seats/all", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].eventSeatId").value(10L));
    }

    @Test
    public void shouldAddSeatsBySectorWhenOrganizer() throws Exception {
        AddSeatsBySectorToEvent request = new AddSeatsBySectorToEvent();
        request.setSector("A");
        request.setPrice(BigDecimal.valueOf(120.0));

        EventSeatDTO seatDTO = new EventSeatDTO(11L, EventSeatStatus.FREE, BigDecimal.valueOf(120.0), "A", 1, 2);

        when(eventSeatService.addSeatsBySector(eq(1L), any(AddSeatsBySectorToEvent.class), eq(organizerUserId)))
                .thenReturn(List.of(seatDTO));

        mockMvc.perform(post("/api/events/{eventId}/seats", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    public void shouldAddSeatsByRowNumberWhenOrganizer() throws Exception {
        AddSeatsBySectorAndRowNumberToEvent request = new AddSeatsBySectorAndRowNumberToEvent();
        request.setSector("A");
        request.setRowNumber(1);
        request.setPrice(BigDecimal.valueOf(100.0));

        when(eventSeatService.addSeatsByRowNumber(eq(1L), any(AddSeatsBySectorAndRowNumberToEvent.class), eq(organizerUserId)))
                .thenReturn(List.of());

        mockMvc.perform(post("/api/events/{eventId}/seats/row", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    public void shouldAddSeatsBySeatNumberWhenOrganizer() throws Exception {
        AddSeatsBySeatNumbersToEvent request = new AddSeatsBySeatNumbersToEvent();
        request.setSector("A");
        request.setRowNumber(1);
        request.setSeatNumbers(List.of(1, 2, 3));
        request.setPrice(BigDecimal.valueOf(100.0));

        when(eventSeatService.addSeatsBySeatNumber(eq(1L), any(AddSeatsBySeatNumbersToEvent.class), eq(organizerUserId)))
                .thenReturn(List.of());

        mockMvc.perform(post("/api/events/{eventId}/seats/seat-numbers", 1L)
                        .with(user(organizerUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    public void shouldDeleteAllSeatsWhenOrganizer() throws Exception {
        when(eventSeatService.deleteAllSeats(1L, organizerUserId)).thenReturn(List.of());

        mockMvc.perform(delete("/api/events/{eventId}/seats/all", 1L)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isCreated());
    }

    @Test
    public void shouldDeleteSeatsBySectorWhenOrganizer() throws Exception {
        when(eventSeatService.deleteSeatsBySector(1L, "A", organizerUserId)).thenReturn(List.of());

        mockMvc.perform(delete("/api/events/{eventId}/seats/sector/{sector}", 1L, "A")
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());
    }

    @Test
    public void shouldDeleteSeatsByRowNumbersWhenOrganizer() throws Exception {
        when(eventSeatService.deleteSeatsByRowNumbers(1L, "A", 1, organizerUserId)).thenReturn(List.of());

        mockMvc.perform(delete("/api/events/{eventId}/seats/sector/{sector}/row/{rowNumber}", 1L, "A", 1)
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());
    }

    @Test
    public void shouldDeleteSeatsBySeatNumberWhenOrganizer() throws Exception {
        when(eventSeatService.deleteSeatsBySeatNumber(1L, "A", 1, List.of(1, 2), organizerUserId)).thenReturn(List.of());

        mockMvc.perform(delete("/api/events/{eventId}/seats/sector/{sector}/row/{rowNumber}/seat-numbers", 1L, "A", 1)
                        .param("seatNumbers", "1,2")
                        .with(user(organizerUserDetails)))
                .andExpect(status().isOk());
    }
}
