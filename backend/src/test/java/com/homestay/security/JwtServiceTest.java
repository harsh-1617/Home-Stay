package com.homestay.security;

import com.homestay.entity.Role;
import com.homestay.entity.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "01234567890123456789012345678901";

    @Test
    void rejectsSecretsShorterThan32Characters() {
        assertThrows(IllegalStateException.class, () -> new JwtService("short-secret", 15));
    }

    @Test
    void generatesHs256TokenWithSubjectAndRoleClaims() {
        UUID userId = UUID.randomUUID();
        User user = user(userId, Role.OWNER);
        JwtService jwtService = new JwtService(SECRET, 15);

        String token = jwtService.generateAccessToken(user);
        String headerJson = new String(
                Base64.getUrlDecoder().decode(token.split("\\.")[0]), StandardCharsets.UTF_8);
        String payloadJson = new String(
                Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);

        assertTrue(headerJson.contains("\"alg\":\"HS256\""));
        assertTrue(payloadJson.contains("\"sub\":\"" + userId + "\""));
        assertTrue(payloadJson.contains("\"role\":\"OWNER\""));

        AuthUser parsed = jwtService.parseAccessToken(token);
        assertEquals(userId, parsed.id());
        assertEquals(Role.OWNER, parsed.role());
    }

    @Test
    void rejectsTokensSignedWithAnotherSecret() {
        User user = user(UUID.randomUUID(), Role.STUDENT);
        String token = new JwtService(SECRET, 15).generateAccessToken(user);
        JwtService other = new JwtService("abcdefghijklmnopqrstuvwxyz123456", 15);

        assertThrows(JwtException.class, () -> other.parseAccessToken(token));
    }

    @Test
    void rejectsExpiredTokens() {
        User user = user(UUID.randomUUID(), Role.STUDENT);
        String expired = new JwtService(SECRET, -1).generateAccessToken(user);
        JwtService jwtService = new JwtService(SECRET, 15);

        assertThrows(JwtException.class, () -> jwtService.parseAccessToken(expired));
    }

    private User user(UUID id, Role role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        return user;
    }
}
