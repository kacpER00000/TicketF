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
import org.ticketf_backend.dto.CityDTO;
import org.ticketf_backend.dto.CitySummaryDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.AddCityRequest;
import org.ticketf_backend.request.UpdateCityRequest;
import org.ticketf_backend.service.CityService;
import org.ticketf_backend.service.EventService;
import org.ticketf_backend.service.JwtService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CityController.class)
@Import(SecurityConfig.class)
public class CityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CityService cityService;

    @MockitoBean
    private EventService eventService;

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
    public void shouldGetAllCities() throws Exception {
        CitySummaryDTO city1 = new CitySummaryDTO();
        city1.setCityId(1L);
        city1.setCityName("Warsaw");

        when(cityService.getAllCities()).thenReturn(List.of(city1));

        mockMvc.perform(get("/api/cities")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cityName").value("Warsaw"));
    }

    @Test
    public void shouldGetCityById() throws Exception {
        CityDTO city = new CityDTO();
        city.setCityId(1L);
        city.setCityName("Warsaw");

        when(cityService.getCityById(1L)).thenReturn(city);

        mockMvc.perform(get("/api/cities/{cityId}", 1L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cityName").value("Warsaw"));
    }

    @Test
    public void shouldGetRecommendations() throws Exception {
        CitySummaryDTO city = new CitySummaryDTO();
        city.setCityId(1L);
        city.setCityName("Warsaw");

        when(cityService.getTheMostPopularCities()).thenReturn(List.of(city));

        mockMvc.perform(get("/api/cities/recommendations")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cityName").value("Warsaw"));
    }

    @Test
    public void shouldNotGetCityByIdNotFound() throws Exception {
        when(cityService.getCityById(99L)).thenThrow(new NoSuchElementException());

        mockMvc.perform(get("/api/cities/{cityId}", 99L)
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    public void shouldAddCityWhenAdmin() throws Exception {
        AddCityRequest request = new AddCityRequest();
        request.setCityCode("WAW");
        request.setCityName("Warsaw");

        CitySummaryDTO citySummaryDTO = new CitySummaryDTO();
        citySummaryDTO.setCityId(1L);
        citySummaryDTO.setCityCode("WAW");
        citySummaryDTO.setCityName("Warsaw");

        when(cityService.addCity(any(AddCityRequest.class))).thenReturn(citySummaryDTO);

        mockMvc.perform(post("/api/cities")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cityName").value("Warsaw"));
    }

    @Test
    public void shouldNotAddCityWhenUser() throws Exception {
        AddCityRequest request = new AddCityRequest();
        request.setCityCode("WAW");
        request.setCityName("Warsaw");

        mockMvc.perform(post("/api/cities")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void shouldUpdateCityWhenAdmin() throws Exception {
        UpdateCityRequest request = new UpdateCityRequest();
        request.setCityId(1L);
        request.setCityName("Warszawa");

        CitySummaryDTO citySummaryDTO = new CitySummaryDTO();
        citySummaryDTO.setCityId(1L);
        citySummaryDTO.setCityName("Warszawa");

        when(cityService.updateCity(any(UpdateCityRequest.class))).thenReturn(citySummaryDTO);

        mockMvc.perform(patch("/api/cities")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cityName").value("Warszawa"));
    }

    @Test
    public void shouldNotUpdateCityWhenUser() throws Exception {
        UpdateCityRequest request = new UpdateCityRequest();
        request.setCityId(1L);
        request.setCityName("Warszawa");

        mockMvc.perform(patch("/api/cities")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
