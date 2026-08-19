package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.ticketf_backend.details.CustomUserDetails;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.request.RegisterUserRequest;
import org.ticketf_backend.service.UserService;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping
    public ResponseEntity<UserDTO> getUserInfo(Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails)authentication.getPrincipal();
        UserDTO userFromDb = userService.getUserById(loggedUser.getUserId());
        return ResponseEntity.ok(userFromDb);
    }

    @PutMapping
    public ResponseEntity<UserDTO> updateUserInfo(Authentication authentication, @RequestBody RegisterUserRequest updateRequest) {
        CustomUserDetails loggedUser = (CustomUserDetails)authentication.getPrincipal();
        UserDTO updatedUser = userService.updateUser(updateRequest, loggedUser.getUserId());
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteUserInfo(Authentication authentication) {
        CustomUserDetails loggedUser = (CustomUserDetails)authentication.getPrincipal();
        userService.deleteUser(loggedUser.getUserId());
        return ResponseEntity.noContent().build();
    }

}
