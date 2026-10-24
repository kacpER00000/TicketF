package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.dto.CloudinaryDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.service.CloudinaryService;
import org.ticketf_backend.service.JwtService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CloudinaryController.class)
@Import(SecurityConfig.class)
public class CloudinaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
    public void shouldGetSignatureWhenOrganizer() throws Exception {
        CloudinaryDTO dto = new CloudinaryDTO("test-signature");
        when(cloudinaryService.apiSignRequest()).thenReturn(dto);

        mockMvc.perform(get("/api/cloudinary/sign")
                        .with(user("orgUser").authorities(new SimpleGrantedAuthority("ROLE_ORGANIZER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signature").value("test-signature"));
    }

    @Test
    public void shouldGetSignatureWhenAdmin() throws Exception {
        CloudinaryDTO dto = new CloudinaryDTO("admin-signature");
        when(cloudinaryService.apiSignRequest()).thenReturn(dto);

        mockMvc.perform(get("/api/cloudinary/sign")
                        .with(user("adminUser").authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signature").value("admin-signature"));
    }

    @Test
    public void shouldNotGetSignatureWhenUser() throws Exception {
        mockMvc.perform(get("/api/cloudinary/sign")
                        .with(user("testUser").authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }
}
