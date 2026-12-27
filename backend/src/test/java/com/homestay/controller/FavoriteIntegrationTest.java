package com.homestay.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homestay.entity.GenderPolicy;
import com.homestay.entity.Locality;
import com.homestay.entity.Property;
import com.homestay.entity.PropertyStatus;
import com.homestay.entity.PropertyType;
import com.homestay.entity.Role;
import com.homestay.entity.User;
import com.homestay.repository.FavoriteRepository;
import com.homestay.repository.LocalityRepository;
import com.homestay.repository.PropertyRepository;
import com.homestay.repository.UserRepository;
import com.homestay.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "seed"})
@Testcontainers
@Transactional
class FavoriteIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private LocalityRepository localityRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void rejectsUnauthenticatedFavoriteRequestsWith401() throws Exception {
        UUID propertyId = anyPublishedProperty().getId();

        mockMvc.perform(get("/api/favorites"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Unauthorized"));

        mockMvc.perform(post("/api/favorites/{propertyId}", propertyId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(delete("/api/favorites/{propertyId}", propertyId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void studentCanSaveListAndUnsaveHomesIdempotently() throws Exception {
        String token = signupAndLogin("favorite.student@example.com", "password123", "STUDENT");
        Property property = anyPublishedProperty();
        UUID propertyId = property.getId();
        String propertyTitle = property.getTitle();
        String localityName = property.getLocality().getName();
        String propertyType = property.getPropertyType().name();

        mockMvc.perform(post("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        // Saving the same home twice must stay a no-op, not a 500.
        mockMvc.perform(post("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        User student = userRepository.findByEmail("favorite.student@example.com").orElseThrow();
        assertEquals(1, favoriteRepository.findByIdStudentIdOrderByCreatedAtDesc(student.getId()).size());

        mockMvc.perform(get("/api/favorites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(propertyId.toString()))
                .andExpect(jsonPath("$[0].title").value(propertyTitle))
                .andExpect(jsonPath("$[0].localityName").value(localityName))
                .andExpect(jsonPath("$[0].propertyType").value(propertyType))
                .andExpect(jsonPath("$[0].rentFrom").exists())
                .andExpect(jsonPath("$[0].coverPhotoUrl").exists())
                .andExpect(jsonPath("$[0].bedsLeft").exists());

        mockMvc.perform(delete("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        // Removing again is also idempotent.
        mockMvc.perform(delete("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/favorites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void savingUnknownOrUnpublishedPropertyReturns404() throws Exception {
        String token = signupAndLogin("missing.student@example.com", "password123", "STUDENT");
        UUID unknownId = UUID.randomUUID();
        Property draft = saveDraftProperty("Not yet approved");

        mockMvc.perform(post("/api/favorites/{propertyId}", unknownId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Listing not found"));

        mockMvc.perform(post("/api/favorites/{propertyId}", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Listing not found"));

        User student = userRepository.findByEmail("missing.student@example.com").orElseThrow();
        assertEquals(0, favoriteRepository.findByIdStudentIdOrderByCreatedAtDesc(student.getId()).size());
    }

    @Test
    void ownerAndAdminGet403OnFavorites() throws Exception {
        UUID propertyId = anyPublishedProperty().getId();
        String ownerToken = signupAndLogin("favorite.owner@example.com", "password123", "OWNER");

        mockMvc.perform(get("/api/favorites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Forbidden"));

        mockMvc.perform(post("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/favorites/{propertyId}", propertyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        User admin = userRepository.findByEmail("admin@demo.com").orElseThrow();
        String adminToken = jwtService.generateAccessToken(admin);
        mockMvc.perform(get("/api/favorites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void profilePatchUpdatesOnlyAllowedFieldsAndValidatesInput() throws Exception {
        String signupJson = objectMapper.writeValueAsString(Map.of(
                "email", "profile.student@example.com",
                "password", "password123",
                "fullName", "Old Name",
                "phone", "9000000001",
                "role", "STUDENT",
                "collegeName", "Old College"));
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson))
                .andExpect(status().isCreated());

        String token = login("profile.student@example.com", "password123");

        mockMvc.perform(patch("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "  New Name  ",
                                  "phone": " 9000000002 ",
                                  "collegeName": "  New College ",
                                  "email": "hacked@example.com",
                                  "role": "ADMIN",
                                  "password": "changed-password",
                                  "ownerVerified": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("New Name"))
                .andExpect(jsonPath("$.phone").value("9000000002"))
                .andExpect(jsonPath("$.collegeName").value("New College"))
                .andExpect(jsonPath("$.email").value("profile.student@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.ownerVerified").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"profile.student@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" \",\"phone\":\"9000000002\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());

        mockMvc.perform(patch("/api/auth/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Guest\",\"phone\":\"9000000002\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private Property anyPublishedProperty() {
        return propertyRepository.findAll().stream()
                .filter(property -> property.getStatus() == PropertyStatus.PUBLISHED)
                .findFirst()
                .orElseThrow();
    }

    private Property saveDraftProperty(String title) {
        User owner = userRepository.findByEmail("owner@demo.com").orElseThrow();
        Locality locality = localityRepository.findByName("Akota").orElseThrow();

        Property property = new Property();
        property.setOwner(owner);
        property.setLocality(locality);
        property.setTitle(title);
        property.setDescription("Draft property used in favorite tests.");
        property.setAddressLine("1, Test Road, Vadodara");
        property.setLat(locality.getLat());
        property.setLng(locality.getLng());
        property.setPropertyType(PropertyType.FLAT);
        property.setGenderPolicy(GenderPolicy.ANY);
        property.setRules("Test rules");
        property.setStatus(PropertyStatus.DRAFT);
        property.setAvgRating(BigDecimal.ZERO);
        property.setReviewCount(0);
        return propertyRepository.saveAndFlush(property);
    }

    private String signupAndLogin(String email, String password, String role) throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password,
                                "fullName", "Test User",
                                "phone", "9876543210",
                                "role", role))))
                .andExpect(status().isCreated());
        return login(email, password);
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }
}
