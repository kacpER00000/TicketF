package org.ticketf_backend.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.service.CustomUserDetailsService;
import org.ticketf_backend.service.JwtService;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class JwtAuthenticationFilterTest {
    @Mock
    private JwtService jwtService;
    @Mock
    private CustomUserDetailsService customUserDetailsService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private FilterChain filterChain;
    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @AfterEach
    void tearDown(){
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldContinueFilterChainIfNoCookies() throws ServletException, IOException {
        when(request.getCookies()).thenReturn(null);
        jwtAuthenticationFilter.doFilter(request,response,filterChain);
        verify(filterChain,times(1))
                .doFilter(request,response);
        verifyNoInteractions(jwtService);
        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());
    }

    @Test
    void shouldContinueFilterChainIfNoAccessTokenCookie() throws ServletException, IOException {
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("other", "value")});
        jwtAuthenticationFilter.doFilter(request,response,filterChain);
        verify(filterChain,times(1))
                .doFilter(request,response);
        verifyNoInteractions(jwtService);
        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());
    }

    @Test
    void shouldAuthenticateUser() throws ServletException, IOException {
        String jwt = "Valid token";
        String email = "test@example.com";

        CustomUserDetails mockedUserDetails = mock(CustomUserDetails.class);

        when(request.getCookies())
                .thenReturn(new Cookie[]{new Cookie("access-token", jwt)});

        when(jwtService.extractUsername(jwt))
                .thenReturn(email);

        doReturn(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .when(mockedUserDetails)
                .getAuthorities();

        when(customUserDetailsService.loadUserByUsername(email))
                .thenReturn(mockedUserDetails);

        when(jwtService.isTokenValid(jwt, mockedUserDetails))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        verify(filterChain, times(1))
                .doFilter(request, response);

        assertNotNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        assertEquals(
                mockedUserDetails,
                SecurityContextHolder.getContext()
                        .getAuthentication()
                        .getPrincipal()
        );
    }
}
