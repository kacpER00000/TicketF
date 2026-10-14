package org.ticketf_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class JwtServiceTest {

    private JwtService jwtService;

    // 256-bit (32 bytes) Base64 encoded key
    private static final String SECRET_KEY = "dGhpc2lzYXNlY3JldGtleWZvcnRlc3Rpbmdqd3RzZXJ2aWNlMTIzNDU2Nzg5MA==";
    private static final Long EXPIRATION_MS = 3600000L; // 1 hour

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        jwtService = new JwtService(redisTemplate);
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(jwtService, "expiration", EXPIRATION_MS);
    }

    private UserDetails user() {
        return User.withUsername("testuser@example.com")
                .password("password")
                .authorities(Collections.emptyList())
                .build();
    }

    @Test
    public void shouldReturnFalseWhenTokenIsBlacklisted() {
        UserDetails userDetails = user();
        String token = jwtService.generateToken(new HashMap<>(), userDetails);
        when(redisTemplate.hasKey("blacklist:" + token)).thenReturn(true);

        assertTrue(jwtService.isTokenOnBlacklist(token));
        assertFalse(jwtService.isTokenValid(token, userDetails));
    }

    @Test
    public void shouldNotBeOnBlacklistWhenKeyMissing() {
        when(redisTemplate.hasKey(anyString())).thenReturn(false);

        assertFalse(jwtService.isTokenOnBlacklist("token"));
    }

    @Test
    public void shouldAddTokenToBlacklistWithTtl() {
        String token = jwtService.generateToken(new HashMap<>(), user());

        jwtService.addTokenToBlacklist(token);

        verify(valueOperations).set(eq("blacklist:" + token), eq("1"), longThat(ttl -> ttl > 0 && ttl <= EXPIRATION_MS), eq(TimeUnit.MILLISECONDS));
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
        JwtService expiredJwtService = new JwtService(redisTemplate);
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
