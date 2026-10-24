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
import org.ticketf_backend.dto.LocationDTO;
import org.ticketf_backend.dto.LocationSummaryDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.AddLocationRequest;
import org.ticketf_backend.request.UpdateLocationRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.EventService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.LocationService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LocationController.class)
@Import(SecurityConfig.class)
public class LocationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LocationService locationService;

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
    public void shouldGetAllLocations() throws Exception {
        LocationSummaryDTO dto = new LocationSummaryDTO();
        dto.setLocationId(1L);
        dto.setName("National Stadium");

        Page<LocationSummaryDTO> page = new PageImpl<>(List.of(dto));

        when(locationService.getAllLocations(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/locations")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("National Stadium"));
    }

    @Test
    public void shouldGetLocationById() throws Exception {
        LocationDTO dto = new LocationDTO();
        dto.setLocationId(1L);
        dto.setName("National Stadium");

        when(locationService.getLocationById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/locations/{locationId}", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("National Stadium"));
    }

    @Test
    public void shouldNotGetLocationByIdNotFound() throws Exception {
        when(locationService.getLocationById(99L)).thenThrow(new NoSuchElementException());

        mockMvc.perform(get("/api/locations/{locationId}", 99L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldGetLocationsByCity() throws Exception {
        LocationSummaryDTO dto = new LocationSummaryDTO();
        dto.setLocationId(1L);

        when(locationService.getLocationsByCityId(5L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/locations/city/{cityId}", 5L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }

    @Test
    public void shouldAddLocationWhenAdmin() throws Exception {
        AddLocationRequest request = new AddLocationRequest(1L, "Main St", "Arena", "img_123", "http://img");
        LocationSummaryDTO dto = new LocationSummaryDTO();
        dto.setLocationId(10L);
        dto.setName("Arena");

        when(locationService.addLocation(any(AddLocationRequest.class))).thenReturn(dto);

        mockMvc.perform(post("/api/locations")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Arena"));
    }

    @Test
    public void shouldNotAddLocationWhenUser() throws Exception {
        AddLocationRequest request = new AddLocationRequest(1L, "Main St", "Arena", "img_123", "http://img");

        mockMvc.perform(post("/api/locations")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void shouldUpdateLocationWithImageChangeWhenAdmin() throws Exception {
        UpdateLocationRequest request = new UpdateLocationRequest(1L, 1L, "Main St", "Updated Arena", true, "new_img", "http://new_img");
        
        LocationDTO existingLocation = new LocationDTO();
        existingLocation.setLocationId(1L);
        existingLocation.setImgId("old_img_id");

        LocationSummaryDTO updatedLocation = new LocationSummaryDTO();
        updatedLocation.setLocationId(1L);
        updatedLocation.setName("Updated Arena");

        when(locationService.getLocationById(1L)).thenReturn(existingLocation);
        when(locationService.updateLocation(any(UpdateLocationRequest.class))).thenReturn(updatedLocation);

        mockMvc.perform(patch("/api/locations")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Arena"));

        verify(cloudinaryService, times(1)).deleteImage("old_img_id");
    }
}
