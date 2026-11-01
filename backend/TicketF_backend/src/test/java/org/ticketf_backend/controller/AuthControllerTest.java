package org.ticketf_backend.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.request.LoginRequest;
import org.ticketf_backend.request.RegisterOrganizerRequest;
import org.ticketf_backend.request.RegisterUserRequest;
import org.ticketf_backend.service.AuthService;
import org.ticketf_backend.service.UserService;
import tools.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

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
    public void shouldRegisterUser() throws Exception {
        RegisterUserRequest request = new RegisterUserRequest("user@example.com", "password123", "John", "Doe");
        doNothing().when(userService).registerUser(any(RegisterUserRequest.class));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(userService, times(1)).registerUser(any(RegisterUserRequest.class));
    }

    @Test
    public void shouldNotRegisterUserInvalidEmail() throws Exception {
        RegisterUserRequest request = new RegisterUserRequest("invalid-email", "password123", "John", "Doe");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void shouldRegisterOrganizer() throws Exception {
        RegisterOrganizerRequest request = new RegisterOrganizerRequest();
        request.setEmail("organizer@example.com");
        request.setPassword("password123");
        request.setFirstName("Org");
        request.setLastName("User");
        request.setShortName("OrgShort");
        request.setFullName("Org Full Name");

        doNothing().when(userService).registerOrganizer(any(RegisterOrganizerRequest.class));

        mockMvc.perform(post("/api/auth/register-organizer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(userService, times(1)).registerOrganizer(any(RegisterOrganizerRequest.class));
    }

    @Test
    public void shouldLoginSuccessfully() throws Exception {
        LoginRequest loginRequest = new LoginRequest("user@example.com", "password123");
        String cookie = "access-token=mocked-jwt-token; Path=/; Secure; HttpOnly";
        when(authService.login(any(LoginRequest.class))).thenReturn(cookie);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.startsWith(cookie)));
    }

    @Test
    public void shouldNotLoginBadCredentials() throws Exception {
        LoginRequest loginRequest = new LoginRequest("user@example.com", "wrongpassword");

        doThrow(new BadCredentialsException("Bad credentials")).when(authService).login(any(LoginRequest.class));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void shouldLogoutSuccessfully() throws Exception {
        String cookie = "access-token=; Path=/; Max-Age=0";
        when(authService.logout(any())).thenReturn(cookie);

        mockMvc.perform(post("/api/auth/logout").with(user("user@example.com"))
                        .cookie(new Cookie("access-token", "jwt")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.startsWith(cookie)));
    }

    @Test
    public void shouldReturnBadRequestOnLogoutWithoutToken() throws Exception {
        when(authService.logout(any())).thenReturn(null);

        mockMvc.perform(post("/api/auth/logout").with(user("user@example.com")))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void shouldNotLogoutUnauthenticated() throws Exception {
        mockMvc.perform(post("/api/auth/logout"));

        verify(authService, never()).logout(any());
    }
}
