package org.ticketf_backend.service;

import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import org.ticketf_backend.details.CustomUserDetails;

import org.ticketf_backend.request.LoginRequest;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final int MAX_COOKIE_AGE = 3600;
    private final int NO_COOKIE_AGE = 0;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CookieService cookieService;

    public String login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()));
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        Map<String, Object> extraClaims = Map.of("userId", user.getUserId());
        String jwtToken = jwtService.generateToken(extraClaims, user);
        ResponseCookie cookie = ResponseCookie.from("access-token", jwtToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(MAX_COOKIE_AGE)
                .sameSite("Strict")
                .build();
        return cookie.toString();
    }

    public String logout(Cookie[] cookies) {
        if(cookies == null) {
            return null;
        }
        String jwt = cookieService.getTokenFromCookies(cookies);
        if(jwt == null){
            return null;
        }
        jwtService.addTokenToBlacklist(jwt);
        ResponseCookie cookie = cookieService.createCookie("",NO_COOKIE_AGE);
        return cookie.toString();
    }

}
