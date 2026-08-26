package org.ticketf_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    private JwtService jwtService;

    // 256-bit (32 bytes) Base64 encoded key
    private static final String SECRET_KEY = "dGhpc2lzYXNlY3JldGtleWZvcnRlc3Rpbmdqd3RzZXJ2aWNlMTIzNDU2Nzg5MA==";
    private static final Long EXPIRATION_MS = 3600000L; // 1 hour

    @BeforeEach
    public void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(jwtService, "expiration", EXPIRATION_MS);
    }

    @Test
    public void shouldGenerateTokenAndExtractUsername() {
        UserDetails userDetails = User.withUsername("testuser@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("role", "ROLE_USER");

        String token = jwtService.generateToken(extraClaims, userDetails);

        assertNotNull(token);
        assertFalse(token.isEmpty());

        String username = jwtService.extractUsername(token);
        assertEquals("testuser@example.com", username);
    }

    @Test
    public void shouldValidateTokenSuccessfully() {
        UserDetails userDetails = User.withUsername("testuser@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();

        String token = jwtService.generateToken(new HashMap<>(), userDetails);

        boolean isValid = jwtService.isTokenValid(token, userDetails);

        assertTrue(isValid);
    }

    @Test
    public void shouldReturnFalseWhenTokenUsernameDoesNotMatch() {
        UserDetails userDetails1 = User.withUsername("user1@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();

        UserDetails userDetails2 = User.withUsername("user2@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();

        String token = jwtService.generateToken(new HashMap<>(), userDetails1);

        boolean isValid = jwtService.isTokenValid(token, userDetails2);

        assertFalse(isValid);
    }

    @Test
    public void shouldReturnFalseWhenTokenIsExpired() {
        JwtService expiredJwtService = new JwtService();
        ReflectionTestUtils.setField(expiredJwtService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(expiredJwtService, "expiration", -1000L); // Expired 1 sec ago

        UserDetails userDetails = User.withUsername("expired@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();

        String expiredToken = expiredJwtService.generateToken(new HashMap<>(), userDetails);

        assertThrows(Exception.class, () -> jwtService.isTokenValid(expiredToken, userDetails));
    }
}
