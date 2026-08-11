package org.ticketf_backend.controller;

import com.cloudinary.utils.ObjectUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.JwtTokenDTO;
import org.ticketf_backend.request.LoginRequest;
import org.ticketf_backend.request.RegisterOrganizerRequest;
import org.ticketf_backend.request.RegisterUserRequest;
import org.ticketf_backend.service.JwtService;
import org.ticketf_backend.service.UserService;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<Void> registerUser(@Valid @RequestBody RegisterUserRequest registerUserRequest) {
        userService.registerUser(registerUserRequest);
        return  ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/register-organizer")
    public ResponseEntity<Void> registerOrganizer(@Valid @RequestBody RegisterOrganizerRequest registerOrganizerRequest) {
        userService.registerOrganizer(registerOrganizerRequest);
        return  ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<JwtTokenDTO> login(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()));
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        Map<String, Object> extraClaims = Map.of("userId", user.getUserId());
        JwtTokenDTO jwtTokenDTO = new JwtTokenDTO(jwtService.generateToken(extraClaims, user));
        return ResponseEntity.ok(jwtTokenDTO);
    }
}
