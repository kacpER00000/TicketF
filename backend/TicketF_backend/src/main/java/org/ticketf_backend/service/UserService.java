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
    @Transactional
    public UserDTO updateUser(UserRequest updateRequest, Long loggedUserId) {
        User userToUpdate = getUserEntity(loggedUserId);
        userToUpdate.setFirstName(updateRequest.getFirstName());
        userToUpdate.setLastName(updateRequest.getLastName());
        userToUpdate.setEmail(updateRequest.getEmail());
        userToUpdate.setPassword(passwordEncoder.encode(updateRequest.getPassword()));
        userRepository.save(userToUpdate);
        return mapToDTO(userToUpdate);
    }
    public void deleteUser(Long loggedUserId) {
        User userToDelete = getUserEntity(loggedUserId);
        userRepository.delete(userToDelete);
    }

    public UserDTO getUserById(Long loggedUserId) {
        User userToGet = getUserEntity(loggedUserId);
        return mapToDTO(userToGet);
    }

    private UserDTO mapToDTO(User user) {
        return new UserDTO(user.getEmail(),user.getFirstName(), user.getLastName());
    }

    private User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User with this id don't exist"));
    }
}
