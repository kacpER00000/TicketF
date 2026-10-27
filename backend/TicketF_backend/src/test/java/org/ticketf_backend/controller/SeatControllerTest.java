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
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.dto.SeatDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.AddSeatsRequest;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.SeatService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SeatController.class)
@Import(SecurityConfig.class)
public class SeatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SeatService seatService;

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

    @BeforeEach
    public void setup() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest request = invocation.getArgument(0);
            HttpServletResponse response = invocation.getArgument(1);
            FilterChain filterChain = invocation.getArgument(2);
            filterChain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
    }

    @Test
    public void shouldGetSeatsForLocation() throws Exception {
        SeatDTO seat = new SeatDTO();
        seat.setSeatId(10L);
        seat.setSector("A");
        seat.setRowNumber(1);

        when(seatService.getSeats(1L, "A", 1)).thenReturn(List.of(seat));

        mockMvc.perform(get("/api/locations/{locationId}/seats", 1L)
                        .param("sector", "A")
                        .param("row_number", "1")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seatId").value(10L));
    }

    @Test
    public void shouldGetSeatById() throws Exception {
        SeatDTO seat = new SeatDTO();
        seat.setSeatId(10L);

        when(seatService.getSeatById(10L)).thenReturn(seat);

        mockMvc.perform(get("/api/seats/{seatId}", 10L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatId").value(10L));
    }

    @Test
    public void shouldNotGetSeatByIdNotFound() throws Exception {
        when(seatService.getSeatById(99L)).thenThrow(new NoSuchElementException());

        mockMvc.perform(get("/api/seats/{seatId}", 99L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldAddSeatsWhenAdmin() throws Exception {
        AddSeatsRequest request = new AddSeatsRequest(1L, "A", 1, List.of(1, 2, 3));
        SeatDTO seatDTO = new SeatDTO();
        seatDTO.setSeatId(10L);

        when(seatService.addSeats(any(AddSeatsRequest.class))).thenReturn(List.of(seatDTO));

        mockMvc.perform(post("/api/seats")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    public void shouldNotAddSeatsWhenUser() throws Exception {
        AddSeatsRequest request = new AddSeatsRequest(1L, "A", 1, List.of(1, 2, 3));

        mockMvc.perform(post("/api/seats")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void shouldDeleteSeatsByIdsWhenAdmin() throws Exception {
        doNothing().when(seatService).removeSeats(List.of(10L, 11L));

        mockMvc.perform(delete("/api/seats")
                        .param("seatIds", "10,11")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());

        verify(seatService, times(1)).removeSeats(List.of(10L, 11L));
    }

    @Test
    public void shouldDeleteSeatsBySectorOrRowNumberWhenAdmin() throws Exception {
        doNothing().when(seatService).removeSeats(1L, "A", 1);

        mockMvc.perform(delete("/api/locations/{locationId}/seats", 1L)
                        .param("sector", "A")
                        .param("row_number", "1")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());

        verify(seatService, times(1)).removeSeats(1L, "A", 1);
    }
}
