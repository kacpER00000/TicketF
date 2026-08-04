package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.RoleRepository;
import org.ticketf_backend.repository.UserRepository;
import org.ticketf_backend.request.UserRequest;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public void registerUser(UserRequest registerRequest) {
        if(userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        if(!registerRequest.getRole().equals("organizer") && !registerRequest.getRole().equals("user") && !registerRequest.getRole().equals("admin")) {
            throw new IllegalArgumentException("Invalid role");
        }
        User user = new User(registerRequest.getEmail(), passwordEncoder.encode(registerRequest.getPassword()), registerRequest.getFirstName(), registerRequest.getLastName());
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Critical Error: Role 'user' not found in database dictionary."));
        user.addRole(userRole);

        if(registerRequest.getRole().equals("organizer")) {
            Role organizerRole = roleRepository.findByName("ROLE_ORGANIZER")
                    .orElseThrow(() -> new IllegalStateException("Critical Error: Role 'organizer' not found in database dictionary."));
            user.addRole(organizerRole);
        }
        if(registerRequest.getRole().equals("admin")) {
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseThrow(() -> new IllegalStateException("Critical Error: Role 'admin' not found in database dictionary."));
            user.addRole(adminRole);
        }
        userRepository.save(user);
    }

    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public User getUserByEmail(String email){
        return userRepository.findByEmail(email).orElse(null);
    }


    @Transactional
    public UserDTO updateUser(UserRequest updateRequest, UUID loggedUserId) {
        User userToUpdate = getUserEntity(loggedUserId);
        userToUpdate.setFirstName(updateRequest.getFirstName());
        userToUpdate.setLastName(updateRequest.getLastName());
        userToUpdate.setEmail(updateRequest.getEmail());
        userToUpdate.setPassword(passwordEncoder.encode(updateRequest.getPassword()));
        userRepository.save(userToUpdate);
        return mapToDTO(userToUpdate);
    }
    public void deleteUser(UUID loggedUserId) {
        User userToDelete = getUserEntity(loggedUserId);
        userRepository.delete(userToDelete);
    }

    public UserDTO getUserById(UUID loggedUserId) {
        User userToGet = getUserEntity(loggedUserId);
        return mapToDTO(userToGet);
    }

    private UserDTO mapToDTO(User user) {
        return new UserDTO(user.getEmail(),user.getFirstName(), user.getLastName());
    }

    private User getUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User with this id don't exist"));
    }
}
