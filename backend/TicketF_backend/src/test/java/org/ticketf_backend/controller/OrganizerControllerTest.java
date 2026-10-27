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
import org.ticketf_backend.dto.OrganizerDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.UpdateOrganizerRequest;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.OrganizerService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrganizerController.class)
@Import(SecurityConfig.class)
public class OrganizerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrganizerService organizerService;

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
    public void shouldGetAllOrganizers() throws Exception {
        OrganizerDTO dto = new OrganizerDTO();
        dto.setOrganizerId(1L);
        dto.setShortName("OrgShort");

        when(organizerService.getAllOrganizers()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/organizers")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].shortName").value("OrgShort"));
    }

    @Test
    public void shouldGetOrganizerById() throws Exception {
        OrganizerDTO dto = new OrganizerDTO();
        dto.setOrganizerId(1L);
        dto.setShortName("OrgShort");

        when(organizerService.getOrganizerById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/organizers/{organizerID}", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortName").value("OrgShort"));
    }

    @Test
    public void shouldNotGetOrganizerByIdNotFound() throws Exception {
        when(organizerService.getOrganizerById(99L)).thenThrow(new NoSuchElementException());

        mockMvc.perform(get("/api/organizers/{organizerID}", 99L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldUpdateOrganizerWithImageChangeWhenOrganizer() throws Exception {
        UpdateOrganizerRequest request = new UpdateOrganizerRequest(1L, "NewShort", "NewFull", true, "new_img", "http://new_img");

        OrganizerDTO existingOrg = new OrganizerDTO();
        existingOrg.setOrganizerId(1L);
        existingOrg.setImgId("old_img_id");

        OrganizerDTO updatedOrg = new OrganizerDTO();
        updatedOrg.setOrganizerId(1L);
        updatedOrg.setShortName("NewShort");

        when(organizerService.getOrganizerById(1L)).thenReturn(existingOrg);
        when(organizerService.updateOrganizer(any(UpdateOrganizerRequest.class))).thenReturn(updatedOrg);

        mockMvc.perform(patch("/api/organizers")
                        .with(user("orgUser").authorities(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortName").value("NewShort"));

        verify(cloudinaryService, times(1)).deleteImage("old_img_id");
    }

    @Test
    public void shouldNotUpdateOrganizerWhenUser() throws Exception {
        UpdateOrganizerRequest request = new UpdateOrganizerRequest(1L, "NewShort", "NewFull", false, null, null);

        mockMvc.perform(patch("/api/organizers")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
