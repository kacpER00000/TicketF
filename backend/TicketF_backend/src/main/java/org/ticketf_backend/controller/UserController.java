package org.ticketf_backend.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public ResponseEntity<UserDTO> getUserInfo(@AuthenticationPrincipal CustomUserDetails loggedUser) {
        UserDTO userFromDb = userService.getUserById(loggedUser.getUserId());
        return ResponseEntity.ok(userFromDb);
    }

    @PutMapping
    public ResponseEntity<UserDTO> updateUserInfo(@AuthenticationPrincipal CustomUserDetails loggedUser, @RequestBody RegisterUserRequest updateRequest) {
        UserDTO updatedUser = userService.updateUser(updateRequest, loggedUser.getUserId());
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteUserInfo(@AuthenticationPrincipal CustomUserDetails loggedUser) {
        userService.deleteUser(loggedUser.getUserId());
        return ResponseEntity.noContent().build();
    }

}
