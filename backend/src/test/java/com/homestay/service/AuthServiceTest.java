package com.homestay.service;

import com.homestay.dto.LoginRequest;
import com.homestay.dto.SignupRequest;
import com.homestay.dto.UpdateProfileRequest;
import com.homestay.dto.UserDto;
import com.homestay.entity.Role;
import com.homestay.entity.User;
import com.homestay.repository.UserRepository;
import com.homestay.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void signupNormalizesEmailTrimsFieldsAndHashesPassword() {
        SignupRequest request = new SignupRequest(
                "  Aarav@Example.COM ", "password123", " Aarav Shah ", "9876543210",
                Role.STUDENT, "  Navrachana University ");
        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        UserDto dto = authService.signup(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertEquals("aarav@example.com", saved.getEmail());
        assertEquals("Aarav Shah", saved.getFullName());
        assertEquals("9876543210", saved.getPhone());
        assertEquals("Navrachana University", saved.getCollegeName());
        assertEquals("bcrypt-hash", saved.getPasswordHash());
        assertEquals(Role.STUDENT, saved.getRole());
        assertFalse(saved.isOwnerVerified());

        assertEquals(saved.getEmail(), dto.email());
        assertEquals("Aarav Shah", dto.fullName());
        assertEquals(Role.STUDENT, dto.role());
        assertFalse(dto.ownerVerified());
    }

    @Test
    void signupRejectsAdminRoleWith400() {
        SignupRequest request = new SignupRequest(
                "admin@example.com", "password123", "Admin", "9876543210", Role.ADMIN, null);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> authService.signup(request));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void signupRejectsDuplicateEmailCaseInsensitivelyWith409() {
        SignupRequest request = new SignupRequest(
                " TAKEN@Example.com ", "password123", "Student", "9876543210", Role.STUDENT, null);
        when(userRepository.existsByEmailIgnoreCase("taken@example.com")).thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> authService.signup(request));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(userRepository).existsByEmailIgnoreCase("taken@example.com");
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void loginNormalizesEmailAndReturnsTokens() {
        User user = user(Role.OWNER, "hashed");
        when(userRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.issue(user))
                .thenReturn(new RefreshTokenService.IssuedToken("refresh-token"));

        AuthService.AuthTokens tokens = authService.login(
                new LoginRequest(" OWNER@Example.COM ", "password123"));

        assertEquals("access-token", tokens.accessToken());
        assertEquals("refresh-token", tokens.refreshToken());
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownEmailWith401() {
        User user = user(Role.STUDENT, "hashed");
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed")).thenReturn(false);
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException wrongPassword = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("student@example.com", "wrong-password")));
        ResponseStatusException unknownEmail = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("missing@example.com", "password123")));

        assertEquals(HttpStatus.UNAUTHORIZED, wrongPassword.getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, unknownEmail.getStatusCode());
        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenService, never()).issue(any());
    }

    @Test
    void refreshRotatesAndSignsNewAccessToken() {
        User user = user(Role.STUDENT, "hashed");
        when(refreshTokenService.rotate("old-refresh"))
                .thenReturn(new RefreshTokenService.Rotation(user, "new-refresh"));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access");

        AuthService.AuthTokens tokens = authService.refresh("old-refresh");

        assertEquals("new-access", tokens.accessToken());
        assertEquals("new-refresh", tokens.refreshToken());
    }

    @Test
    void logoutRevokesRefreshToken() {
        authService.logout("refresh-token");

        verify(refreshTokenService).revoke("refresh-token");
    }

    @Test
    void meReturnsUserDtoAndRejectsMissingUser() {
        User user = user(Role.STUDENT, "hashed");
        user.setFullName("Aarav Shah");
        user.setPhone("9876543210");
        user.setCollegeName("Navrachana University");
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        UUID missingId = UUID.randomUUID();
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        UserDto dto = authService.me(user.getId());
        ResponseStatusException missing = assertThrows(ResponseStatusException.class,
                () -> authService.me(missingId));

        assertEquals(user.getId(), dto.id());
        assertEquals("student@example.com", dto.email());
        assertEquals("Aarav Shah", dto.fullName());
        assertEquals("9876543210", dto.phone());
        assertEquals("Navrachana University", dto.collegeName());
        assertFalse(dto.ownerVerified());
        assertEquals(HttpStatus.UNAUTHORIZED, missing.getStatusCode());
    }

    @Test
    void updateProfileTrimsAllowedFieldsAndKeepsProtectedFieldsUnchanged() {
        User user = user(Role.OWNER, "hashed");
        user.setOwnerVerified(true);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        UserDto dto = authService.updateProfile(user.getId(),
                new UpdateProfileRequest("  New Name ", " 9000000000 ", "   "));

        assertEquals("New Name", user.getFullName());
        assertEquals("9000000000", user.getPhone());
        assertNull(user.getCollegeName());
        assertEquals("owner@example.com", dto.email());
        assertEquals(Role.OWNER, dto.role());
        assertEquals("hashed", user.getPasswordHash());
        assertTrue(dto.ownerVerified());
    }

    @Test
    void updateProfileRejectsMissingUserWith401() {
        UUID missingId = UUID.randomUUID();
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> authService.updateProfile(missingId,
                        new UpdateProfileRequest("New Name", "9000000000", null)));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verify(userRepository, never()).saveAndFlush(any());
    }

    private User user(Role role, String passwordHash) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(role == Role.OWNER ? "owner@example.com" : "student@example.com");
        user.setPasswordHash(passwordHash);
        user.setRole(role);
        user.setFullName("Test User");
        user.setPhone("9999999999");
        return user;
    }
}
