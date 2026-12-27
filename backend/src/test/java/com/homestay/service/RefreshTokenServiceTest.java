package com.homestay.service;

import com.homestay.entity.RefreshToken;
import com.homestay.entity.Role;
import com.homestay.entity.User;
import com.homestay.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository repository;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(repository, 7);
    }

    @Test
    void issueStoresOnlyTheHashAndSetsExpiry() {
        User user = user();
        when(repository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.IssuedToken issued = service.issue(user);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertFalse(issued.rawToken().isBlank());
        assertNotEquals(issued.rawToken(), saved.getTokenHash());
        assertEquals(64, saved.getTokenHash().length());
        assertEquals(user, saved.getUser());
        assertFalse(saved.isRevoked());
        assertTrue(saved.getExpiresAt().isAfter(Instant.now().plus(6, ChronoUnit.DAYS)));
    }

    @Test
    void rotateRevokesOldTokenAndIssuesNewOne() {
        User user = user();
        RefreshToken existing = token(user, false, Instant.now().plus(1, ChronoUnit.DAYS));
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));
        when(repository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.Rotation rotation = service.rotate("old-raw-token");

        assertTrue(existing.isRevoked());
        assertEquals(user, rotation.user());
        assertFalse(rotation.rawToken().isBlank());
        assertNotEquals("old-raw-token", rotation.rawToken());
        verify(repository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void presentingRevokedTokenRevokesAllActiveTokensAndReturns401() {
        User user = user();
        RefreshToken reused = token(user, true, Instant.now().plus(1, ChronoUnit.DAYS));
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.of(reused));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.rotate("reused-raw-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertEquals("Refresh token reuse detected", error.getReason());
        verify(repository).revokeAllActiveByUserId(user.getId());
        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void expiredTokenIsRevokedAndReturns401() {
        User user = user();
        RefreshToken expired = token(user, false, Instant.now().minus(1, ChronoUnit.MINUTES));
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.of(expired));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.rotate("expired-raw-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertTrue(expired.isRevoked());
        verify(repository).save(expired);
        verify(repository, never()).revokeAllActiveByUserId(any());
    }

    @Test
    void unknownOrMissingTokenReturns401() {
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        ResponseStatusException unknown = assertThrows(
                ResponseStatusException.class, () -> service.rotate("unknown-token"));
        ResponseStatusException missing = assertThrows(
                ResponseStatusException.class, () -> service.rotate(" "));

        assertEquals(HttpStatus.UNAUTHORIZED, unknown.getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, missing.getStatusCode());
    }

    @Test
    void revokeMarksActiveTokenRevokedAndIgnoresBlank() {
        RefreshToken token = token(user(), false, Instant.now().plus(1, ChronoUnit.DAYS));
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        service.revoke("raw-token");
        service.revoke(null);
        service.revoke("");

        assertTrue(token.isRevoked());
        verify(repository).save(token);
        verify(repository, times(1)).findByTokenHash(anyString());
    }

    @Test
    void deleteExpiredTokensDelegatesToRepository() {
        when(repository.deleteByExpiresAtBefore(any(Instant.class))).thenReturn(4L);

        assertEquals(4L, service.deleteExpiredTokens());
    }

    @Test
    void rotateMissingRawTokenReturns401WithoutRepositoryCall() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.rotate(null));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verifyNoInteractions(repository);
    }

    private User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("student@example.com");
        user.setRole(Role.STUDENT);
        return user;
    }

    private RefreshToken token(User user, boolean revoked, Instant expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUser(user);
        token.setTokenHash("hash");
        token.setExpiresAt(expiresAt);
        token.setRevoked(revoked);
        return token;
    }
}
