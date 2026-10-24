package org.ticketf_backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.dto.ArtistDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.AddArtistRequest;
import org.ticketf_backend.request.UpdateArtistRequest;
import org.ticketf_backend.service.ArtistService;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import java.util.NoSuchElementException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@WebMvcTest(ArtistController.class)
@Import(SecurityConfig.class)
public class ArtistControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    
    @MockitoBean
    private ArtistService artistService;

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
    @WithMockUser(authorities = "ROLE_USER")
    public void shouldGetArtistById() throws Exception {
        Long artistId = 1L;
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setArtistId(artistId);
        when(artistService.getArtistById(artistId)).thenReturn(artistDTO);
        mockMvc.perform(
                get("/api/artists/{artistId}", artistId).with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artistId").value(artistId));
    }

    @Test
    public void shouldNotGetArtistById() throws Exception {
        Long artistId = 1L;
        doThrow(NoSuchElementException.class).when(artistService).getArtistById(artistId);
        mockMvc.perform(
                        get("/api/artists/{artistId}", artistId)
                                .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldAddArtist() throws Exception {
        AddArtistRequest addArtistRequest = new AddArtistRequest();
        addArtistRequest.setFirstName("firstName");
        addArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        when(artistService.addArtist(addArtistRequest)).thenReturn(artistDTO);
        mockMvc.perform(
                post("/api/artists")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addArtistRequest))

        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.firstName").value(artistDTO.getFirstName()))
        .andExpect(jsonPath("$.lastName").value(artistDTO.getLastName()));
        verify(artistService, times(1)).addArtist(any(AddArtistRequest.class));
    }

    @Test
    public void shouldNotAddArtistNoPermission() throws Exception {
        AddArtistRequest addArtistRequest = new AddArtistRequest();
        addArtistRequest.setFirstName("firstName");
        addArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        mockMvc.perform(
                post("/api/artists")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addArtistRequest))

        )
        .andExpect(status().isForbidden());
        verify(artistService, never()).addArtist(any(AddArtistRequest.class));
    }

    @Test
    public void shouldNotAddArtistAlreadyExists() throws Exception {
        AddArtistRequest addArtistRequest = new AddArtistRequest();
        addArtistRequest.setFirstName("firstName");
        addArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        doThrow(IllegalArgumentException.class).when(artistService).addArtist(addArtistRequest);
        mockMvc.perform(
                        post("/api/artists")
                                .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(addArtistRequest))

                )
                .andExpect(status().isBadRequest());
        verify(artistService, times(1)).addArtist(any(AddArtistRequest.class));
    }

    @Test
    public void shouldUpdateArtist() throws Exception {
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest();
        updateArtistRequest.setArtistId(1L);
        updateArtistRequest.setFirstName("firstName");
        updateArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        when(artistService.updateArtist(updateArtistRequest)).thenReturn(artistDTO);
        mockMvc.perform(
                        patch("/api/artists")
                                .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updateArtistRequest))

                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(artistDTO.getFirstName()))
                .andExpect(jsonPath("$.lastName").value(artistDTO.getLastName()));
        verify(artistService, times(1)).updateArtist(any(UpdateArtistRequest.class));
    }

    @Test
    public void shouldNotUpdateArtistNoPermission() throws Exception {
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest();
        updateArtistRequest.setArtistId(1L);
        updateArtistRequest.setFirstName("firstName");
        updateArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        mockMvc.perform(
                        patch("/api/artists")
                                .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updateArtistRequest))

                )
                .andExpect(status().isForbidden());
        verify(artistService, never()).updateArtist(any(UpdateArtistRequest.class));
    }

    @Test
    public void shouldNotUpdateArtistNotFound() throws Exception {
        UpdateArtistRequest updateArtistRequest = new UpdateArtistRequest();
        updateArtistRequest.setArtistId(1L);
        updateArtistRequest.setFirstName("firstName");
        updateArtistRequest.setLastName("lastName");
        ArtistDTO artistDTO = new ArtistDTO();
        artistDTO.setFirstName("firstName");
        artistDTO.setLastName("lastName");
        doThrow(NoSuchElementException.class).when(artistService).updateArtist(updateArtistRequest);
        mockMvc.perform(
                        patch("/api/artists")
                                .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updateArtistRequest))

                )
                .andExpect(status().isNotFound());
        verify(artistService, times(1)).updateArtist(any(UpdateArtistRequest.class));
    }
}
