package org.ticketf_backend.service;

import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CookieService {
    public ResponseCookie createCookie(String jwtToken, int maxAgeSeconds){
        return ResponseCookie.from("access-token", jwtToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite("Strict")
                .build();
    }

    public String getTokenFromCookies(Cookie[] cookies){
        if(cookies == null){
            return null;
        }
        for (Cookie cookie : cookies) {
            if(cookie.getName().equals("access-token")) {
                return cookie.getValue();
            }
        }
        return null;
    }

}
