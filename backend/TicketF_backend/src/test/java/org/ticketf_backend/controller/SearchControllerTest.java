package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.dto.ArtistSummaryDTO;
import org.ticketf_backend.dto.EventSummaryDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.ticketf_backend.dto.SearchProposedDTO;
import org.ticketf_backend.service.SearchService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.filter.JwtAuthenticationFilter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@Import(SecurityConfig.class)
public class SearchControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchService searchService;
    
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
    void setup() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest request = invocation.getArgument(0);
            HttpServletResponse response = invocation.getArgument(1);
            FilterChain filterChain = invocation.getArgument(2);
            filterChain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());
    }

    @Test
    void proposedSearch_ShouldReturnSearchProposedDTO() throws Exception {
        SearchProposedDTO searchProposedDTO = new SearchProposedDTO();
        
        when(searchService.proposedSearch(anyString(), isNull(), isNull())).thenReturn(searchProposedDTO);

        mockMvc.perform(get("/api/proposed-search")
                        .param("query", "test")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void proposedSearch_WithDates_ShouldPassDatesToService() throws Exception {
        when(searchService.proposedSearch("test", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2)))
                .thenReturn(new SearchProposedDTO());

        mockMvc.perform(get("/api/proposed-search")
                        .param("query", "test")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-02")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(searchService).proposedSearch("test", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2));
    }

    @Test
    void eventsSearch_ShouldReturnPageOfEventSummaryDTO() throws Exception {
        Page<EventSummaryDTO> page = new PageImpl<>(new ArrayList<>());

        when(searchService.eventsSearch(any(Pageable.class), anyString(), isNull(), isNull())).thenReturn(page);

        mockMvc.perform(get("/api/events/search")
                        .param("query", "test")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void eventsSearch_WithDates_ShouldPassDatesToService() throws Exception {
        Page<EventSummaryDTO> page = new PageImpl<>(new ArrayList<>());
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 2);

        when(searchService.eventsSearch(any(Pageable.class), eq("test"), eq(start), eq(end))).thenReturn(page);

        mockMvc.perform(get("/api/events/search")
                        .param("query", "test")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-01-02")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(searchService).eventsSearch(any(Pageable.class), eq("test"), eq(start), eq(end));
    }

    @Test
    void artistsSearch_ShouldReturnPageOfArtistSummaryDTO() throws Exception {
        Page<ArtistSummaryDTO> page = new PageImpl<>(new ArrayList<>());

        when(searchService.artistsSearch(any(Pageable.class), anyString())).thenReturn(page);

        mockMvc.perform(get("/api/artists/search")
                        .param("query", "test")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void locationsSearch_ShouldReturnPageOfLocationSummaryDTO() throws Exception {
        Page<LocationSummaryDTO> page = new PageImpl<>(new ArrayList<>());

        when(searchService.locationsSearch(any(Pageable.class), anyString())).thenReturn(page);

        mockMvc.perform(get("/api/locations/search")
                        .param("query", "test")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
