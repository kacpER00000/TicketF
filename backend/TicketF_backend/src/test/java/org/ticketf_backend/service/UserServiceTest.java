package org.ticketf_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.ticketf_backend.dto.UserDTO;
import org.ticketf_backend.model.Organizer;
import org.ticketf_backend.model.Role;
import org.ticketf_backend.model.User;
import org.ticketf_backend.repository.OrganizerRepository;
import org.ticketf_backend.repository.RoleRepository;
import org.ticketf_backend.repository.UserRepository;
import org.ticketf_backend.request.RegisterOrganizerRequest;
import org.ticketf_backend.request.RegisterUserRequest;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizerRepository organizerRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    public void shouldRegisterUserSuccessfully() {
        RegisterUserRequest request = new RegisterUserRequest("test@example.com", "password123", "John", "Doe");
        Role roleUser = new Role("ROLE_USER");

        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(roleUser));

        assertDoesNotThrow(() -> userService.registerUser(request));
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    public void shouldThrowExceptionWhenRegisteringExistingEmail() {
        RegisterUserRequest request = new RegisterUserRequest("test@example.com", "password123", "John", "Doe");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> userService.registerUser(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void shouldThrowExceptionWhenRoleUserNotFoundDuringRegistration() {
        RegisterUserRequest request = new RegisterUserRequest("test@example.com", "password123", "John", "Doe");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> userService.registerUser(request));
    }

    @Test
    public void shouldRegisterOrganizerSuccessfully() {
        RegisterOrganizerRequest request = new RegisterOrganizerRequest();
        request.setEmail("test@example.com");
        request.setPassword("password123");
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setShortName("OrgShort");
        request.setFullName("Org Full Name");
        request.setImgUrl("http://img");
        request.setImgId("img1");

        Role roleUser = new Role("ROLE_USER");
        Role roleOrganizer = new Role("ROLE_ORGANIZER");
        User user = new User("test@example.com", "encodedPassword", "John", "Doe");
        user.setUserId(UUID.randomUUID());

        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(organizerRepository.existsByShortNameOrFullNameIgnoreCase("OrgShort", "Org Full Name")).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(roleUser));
        when(roleRepository.findByName("ROLE_ORGANIZER")).thenReturn(Optional.of(roleOrganizer));
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        assertDoesNotThrow(() -> userService.registerOrganizer(request));
        verify(userRepository, times(1)).save(any(User.class));
        verify(organizerRepository, times(1)).save(any(Organizer.class));
    }

    @Test
    public void shouldThrowExceptionWhenRegisteringOrganizerWithDuplicateName() {
        RegisterOrganizerRequest request = new RegisterOrganizerRequest();
        request.setEmail("test@example.com");
        request.setPassword("password123");
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setShortName("OrgShort");
        request.setFullName("Org Full Name");

        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(organizerRepository.existsByShortNameOrFullNameIgnoreCase("OrgShort", "Org Full Name")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> userService.registerOrganizer(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void shouldSaveUserSuccessfully() {
        User user = new User("test@example.com", "password", "John", "Doe");
        when(userRepository.save(user)).thenReturn(user);

        User saved = userService.saveUser(user);

        assertNotNull(saved);
        assertEquals("test@example.com", saved.getEmail());
    }

    @Test
    public void shouldGetUserByEmail() {
        String email = "test@example.com";
        User user = new User(email, "password", "John", "Doe");
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));

        User result = userService.getUserByEmail(email);

        assertNotNull(result);
        assertEquals(email, result.getEmail());
    }

    @Test
    public void shouldReturnNullWhenUserNotFoundByEmail() {
        String email = "notfound@example.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        User result = userService.getUserByEmail(email);

        assertNull(result);
    }

    @Test
    public void shouldUpdateUserSuccessfully() {
        UUID userId = UUID.randomUUID();
        User existingUser = new User("old@example.com", "oldPass", "John", "Doe");
        existingUser.setUserId(userId);
        Organizer organizer = new Organizer("Short", "Full", "http://img", "img1");
        organizer.setOrganizerId(10L);
        existingUser.setOrganizerProfile(organizer);

        RegisterUserRequest updateRequest = new RegisterUserRequest("new@example.com", "newPass", "Johnny", "Doe");

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.encode("newPass")).thenReturn("encodedNewPass");

        UserDTO updatedDTO = userService.updateUser(updateRequest, userId);

        assertNotNull(updatedDTO);
        assertEquals("new@example.com", updatedDTO.getEmail());
        assertEquals("Johnny", updatedDTO.getFirstName());
        assertEquals(10L, updatedDTO.getOrganizerId());
        verify(userRepository, times(1)).save(existingUser);
    }

    @Test
    public void shouldDeleteUserSuccessfully() {
        UUID userId = UUID.randomUUID();
        User user = new User("test@example.com", "password", "John", "Doe");
        user.setUserId(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.deleteUser(userId));
        verify(userRepository, times(1)).delete(user);
    }

    @Test
    public void shouldGetUserByIdSuccessfully() {
        UUID userId = UUID.randomUUID();
        User user = new User("test@example.com", "password", "John", "Doe");
        user.setUserId(userId);
        Organizer organizer = new Organizer("Short", "Full", "http://img", "img1");
        organizer.setOrganizerId(10L);
        user.setOrganizerProfile(organizer);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserDTO dto = userService.getUserById(userId);

        assertNotNull(dto);
        assertEquals("test@example.com", dto.getEmail());
        assertEquals("John", dto.getFirstName());
        assertEquals(10L, dto.getOrganizerId());
    }

    @Test
    public void shouldThrowExceptionWhenUserNotFoundById() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> userService.getUserById(userId));
    }
}
