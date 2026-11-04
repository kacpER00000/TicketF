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
import org.ticketf_backend.dto.PaymentTokenDTO;
import org.ticketf_backend.filter.JwtAuthenticationFilter;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.rabbitmq.publisher.PaymentEventPublisher;
import org.ticketf_backend.request.PaymentIntentRequest;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.PaymentService;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PaymentController.class, properties = "stripe.api.webhook_signing_key=whsec_test")
@Import(SecurityConfig.class)
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private PaymentEventPublisher paymentEventPublisher;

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
    public void shouldCreatePaymentIntent() throws Exception {
        UUID orderId = UUID.randomUUID();
        Long eventId = 1L;
        PaymentIntentRequest request = new PaymentIntentRequest(orderId, eventId);
        PaymentTokenDTO tokenDTO = new PaymentTokenDTO("client_secret_xyz");

        when(paymentService.createPaymentIntent(orderId, userId, eventId)).thenReturn(tokenDTO);

        mockMvc.perform(post("/api/payments")
                        .with(user(mockUserDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientSecret").value("client_secret_xyz"));

        verify(paymentService, times(1)).createPaymentIntent(orderId, userId, eventId);
    }

    @Test
    public void shouldRefundPayment() throws Exception {
        UUID paymentId = UUID.randomUUID();

        mockMvc.perform(post("/api/payments/{paymentId}/refund", paymentId)
                        .with(user(mockUserDetails)))
                .andExpect(status().isOk());

        verify(paymentService, times(1)).processRefund(paymentId, userId);
    }

    @Test
    public void shouldReturnBadRequestOnInvalidWebhookSignature() throws Exception {
        String payload = "{}";
        String invalidSignature = "t=123,v1=invalid_sig";

        mockMvc.perform(post("/api/payments/webhook")
                        .header("Stripe-Signature", invalidSignature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }
}
