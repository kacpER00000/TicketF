package org.ticketf_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.UserRepository;
import org.ticketf_backend.request.UserRequest;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public void registerUser(UserRequest registerRequest) {
        if(userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        User user = new User(registerRequest.getEmail(), passwordEncoder.encode(registerRequest.getPassword()), registerRequest.getFirstName(), registerRequest.getLastName());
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
