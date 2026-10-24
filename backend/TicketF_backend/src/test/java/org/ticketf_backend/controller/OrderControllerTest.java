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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.ticketf_backend.config.CustomAuthenticationEntryPoint;
import org.ticketf_backend.config.HttpCookieOAuth2AuthorizationRequestRepository;
import org.ticketf_backend.config.OAuth2SuccessHandler;
import org.ticketf_backend.config.SecurityConfig;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.CreateOrderDTO;
import org.ticketf_backend.dto.OrderDTO;
import org.ticketf_backend.dto.UserSummaryDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.OrderService;
import org.ticketf_backend.status.OrderStatus;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
public class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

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
    public void shouldCreateOrder() throws Exception {
        UUID orderId = UUID.randomUUID();
        CreateOrderDTO createOrderDTO = new CreateOrderDTO(orderId);

        when(orderService.createOrder(userId)).thenReturn(createOrderDTO);

        mockMvc.perform(post("/api/orders")
                        .with(user(mockUserDetails)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()));

        verify(orderService, times(1)).createOrder(userId);
    }

    @Test
    public void shouldGetOrderById() throws Exception {
        UUID orderId = UUID.randomUUID();
        UserSummaryDTO userSummary = new UserSummaryDTO(userId, "John", "Doe", "user@example.com");
        OrderDTO orderDTO = new OrderDTO(orderId, OrderStatus.PENDING, BigDecimal.valueOf(120), null, userSummary, Collections.emptyList());

        when(orderService.getOrderById(orderId, userId)).thenReturn(orderDTO);

        mockMvc.perform(get("/api/orders/" + orderId)
                        .with(user(mockUserDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(120))
                .andExpect(jsonPath("$.userSummary.email").value("user@example.com"));

        verify(orderService, times(1)).getOrderById(orderId, userId);
    }

    @Test
    public void shouldGetUserOrders() throws Exception {
        UUID orderId = UUID.randomUUID();
        UserSummaryDTO userSummary = new UserSummaryDTO(userId, "John", "Doe", "user@example.com");
        OrderDTO orderDTO = new OrderDTO(orderId, OrderStatus.PAID, BigDecimal.valueOf(150), null, userSummary, Collections.emptyList());

        when(orderService.getUserOrders(userId)).thenReturn(List.of(orderDTO));

        mockMvc.perform(get("/api/orders/my")
                        .with(user(mockUserDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(orderId.toString()))
                .andExpect(jsonPath("$[0].status").value("PAID"))
                .andExpect(jsonPath("$[0].totalAmount").value(150));

        verify(orderService, times(1)).getUserOrders(userId);
    }
}
