package org.ticketf_backend.service;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

public class CookieServiceTest {

    private final CookieService cookieService = new CookieService();

    @Test
    public void shouldCreateSecureHttpOnlyCookie() {
        ResponseCookie cookie = cookieService.createCookie("jwt", 3600);

        assertEquals("access-token", cookie.getName());
        assertEquals("jwt", cookie.getValue());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.isSecure());
        assertEquals("/", cookie.getPath());
        assertEquals(Duration.ofSeconds(3600), cookie.getMaxAge());
        assertEquals("Strict", cookie.getSameSite());
    }

    @Test
    public void shouldReturnTokenFromCookies() {
        Cookie[] cookies = {new Cookie("other", "x"), new Cookie("access-token", "jwt")};

        assertEquals("jwt", cookieService.getTokenFromCookies(cookies));
    }

    @Test
    public void shouldReturnNullWhenCookiesNull() {
        assertNull(cookieService.getTokenFromCookies(null));
    }

    @Test
    public void shouldReturnNullWhenNoAccessTokenCookie() {
        assertNull(cookieService.getTokenFromCookies(new Cookie[]{new Cookie("other", "x")}));
    }
}
