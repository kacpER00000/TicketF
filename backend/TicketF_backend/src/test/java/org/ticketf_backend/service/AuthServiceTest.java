package org.ticketf_backend.service;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.request.LoginRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private CookieService cookieService;
    @InjectMocks
    private AuthService authService;

    @Test
    public void shouldLoginAndReturnAccessTokenCookie() {
        User user = new User("user@example.com", "password123", "John", "Doe");
        user.setUserId(UUID.randomUUID());
        user.addRole(new Role("ROLE_USER"));
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken(any(), any())).thenReturn("jwt");

        String cookie = authService.login(new LoginRequest("user@example.com", "password123"));

        assertTrue(cookie.contains("access-token=jwt"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("Secure"));
    }

    @Test
    public void shouldPropagateBadCredentialsOnLogin() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("user@example.com", "wrong")));
        verifyNoInteractions(jwtService);
    }

    @Test
    public void shouldReturnNullOnLogoutWhenCookiesNull() {
        assertNull(authService.logout(null));
        verifyNoInteractions(jwtService, cookieService);
    }

    @Test
    public void shouldReturnNullOnLogoutWhenNoToken() {
        Cookie[] cookies = {new Cookie("other", "x")};
        when(cookieService.getTokenFromCookies(cookies)).thenReturn(null);

        assertNull(authService.logout(cookies));
        verify(jwtService, never()).addTokenToBlacklist(anyString());
    }

    @Test
    public void shouldBlacklistTokenAndClearCookieOnLogout() {
        Cookie[] cookies = {new Cookie("access-token", "jwt")};
        when(cookieService.getTokenFromCookies(cookies)).thenReturn("jwt");
        ResponseCookie cleared = ResponseCookie.from("access-token", "").maxAge(0).build();
        when(cookieService.createCookie(eq(""), eq(0))).thenReturn(cleared);

        String result = authService.logout(cookies);

        verify(jwtService).addTokenToBlacklist("jwt");
        assertEquals(cleared.toString(), result);
    }
}
