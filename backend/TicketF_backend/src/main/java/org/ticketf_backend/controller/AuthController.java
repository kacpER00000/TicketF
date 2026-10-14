package org.ticketf_backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.request.LoginRequest;
import org.ticketf_backend.request.RegisterOrganizerRequest;
import org.ticketf_backend.request.RegisterUserRequest;
import org.ticketf_backend.service.AuthService;
import org.ticketf_backend.service.UserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<Void> registerUser(@Valid @RequestBody RegisterUserRequest registerUserRequest) {
        userService.registerUser(registerUserRequest);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/register-organizer")
    public ResponseEntity<Void> registerOrganizer(@Valid @RequestBody RegisterOrganizerRequest registerOrganizerRequest) {
        userService.registerOrganizer(registerOrganizerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest loginRequest) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, authService.login(loginRequest)).build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String cookie = authService.logout(request.getCookies());
        if(cookie == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie).build();
    }
}
