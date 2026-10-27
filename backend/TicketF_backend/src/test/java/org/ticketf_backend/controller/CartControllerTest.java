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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.CartDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.request.AddToCartRequest;
import org.ticketf_backend.service.CartService;
import org.ticketf_backend.service.JwtService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CartController.class)
@Import(SecurityConfig.class)
public class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CartService cartService;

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

    private CustomUserDetails mockUserDetails;
    private UUID userId;

    @BeforeEach
    public void setup() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest request = invocation.getArgument(0);
            HttpServletResponse response = invocation.getArgument(1);
            FilterChain filterChain = invocation.getArgument(2);
            filterChain.doFilter(request, response);
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        userId = UUID.randomUUID();
        User userEntity = new User("user@example.com", "pass", "John", "Doe");
        userEntity.setUserId(userId);
        userEntity.addRole(new Role("ROLE_USER"));
        mockUserDetails = new CustomUserDetails(userEntity);
    }

    @Test
    public void shouldGetMyCart() throws Exception {
        CartDTO cartDTO = new CartDTO();
        when(cartService.getCart(userId)).thenReturn(cartDTO);

        mockMvc.perform(get("/api/cart/my")
                        .with(user(mockUserDetails)))
                .andExpect(status().isOk());

        verify(cartService, times(1)).getCart(userId);
    }

    @Test
    public void shouldAddToCart() throws Exception {
        AddToCartRequest request = new AddToCartRequest();
        request.setEventId(1L);
        request.setEventSeatsIds(List.of(10L, 11L));

        doNothing().when(cartService).addSeats(any(AddToCartRequest.class), eq(userId));

        mockMvc.perform(post("/api/cart")
                        .with(user(mockUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(cartService, times(1)).addSeats(any(AddToCartRequest.class), eq(userId));
    }

    @Test
    public void shouldDeleteFromCart() throws Exception {
        Long eventId = 1L;
        Long eventSeatId = 10L;

        doNothing().when(cartService).removeSeat(eventId, eventSeatId, userId);

        mockMvc.perform(delete("/api/cart")
                        .param("eventId", eventId.toString())
                        .param("eventSeatId", eventSeatId.toString())
                        .with(user(mockUserDetails)))
                .andExpect(status().isNoContent());

        verify(cartService, times(1)).removeSeat(eventId, eventSeatId, userId);
    }

    @Test
    public void shouldDeleteStandingFromCart() throws Exception {
        Long eventId = 1L;
        Long eventSectorId = 5L;

        doNothing().when(cartService).removeStanding(eventId, eventSectorId, userId);

        mockMvc.perform(delete("/api/cart/standing")
                        .param("eventId", eventId.toString())
                        .param("eventSectorId", eventSectorId.toString())
                        .with(user(mockUserDetails)))
                .andExpect(status().isNoContent());

        verify(cartService, times(1)).removeStanding(eventId, eventSectorId, userId);
    }
}
