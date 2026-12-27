package com.homestay.controller;

import com.homestay.dto.SignupRequest;
import com.homestay.dto.UserDto;
import com.homestay.entity.Role;
import com.homestay.exception.GlobalExceptionHandler;
import com.homestay.service.AuthService;
import com.homestay.service.RefreshCookieService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RefreshCookieService refreshCookieService;

    @Test
    void signupReturns201AndUserDto() throws Exception {
        UUID id = UUID.randomUUID();
        SignupRequest request = new SignupRequest(
                "student@example.com", "password123", "Aarav Shah", "9876543210", Role.STUDENT, null);
        when(authService.signup(any(SignupRequest.class)))
                .thenReturn(new UserDto(id, "student@example.com", "Aarav Shah", Role.STUDENT,
                        "9876543210", null, false));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("student@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.ownerVerified").value(false));
    }

    @Test
    void signupRejectsShortPasswordWithValidationShape() throws Exception {
        SignupRequest request = new SignupRequest(
                "student@example.com", "short", "Aarav Shah", "9876543210", Role.STUDENT, null);

        mockMvc.perform(post("/api/auth/signup")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginSetsRefreshCookieAndReturnsAccessToken() throws Exception {
        when(authService.login(any()))
                .thenReturn(new AuthService.AuthTokens("access-token", "refresh-token"));
        when(refreshCookieService.create("refresh-token"))
                .thenReturn(ResponseCookie.from("refresh_token", "refresh-token")
                        .httpOnly(true).sameSite("Strict").path("/api/auth").build());

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"student@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("refresh_token=refresh-token")));
    }

    @Test
    void refreshValidatesOriginReadsCookieAndSetsRotatedCookie() throws Exception {
        when(refreshCookieService.read(any(HttpServletRequest.class))).thenReturn("old-refresh");
        when(authService.refresh("old-refresh"))
                .thenReturn(new AuthService.AuthTokens("new-access", "new-refresh"));
        when(refreshCookieService.create("new-refresh"))
                .thenReturn(ResponseCookie.from("refresh_token", "new-refresh")
                        .httpOnly(true).sameSite("Strict").path("/api/auth").build());

        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("refresh_token=new-refresh")));

        verify(refreshCookieService).validateOrigin(any(HttpServletRequest.class));
        verify(authService).refresh("old-refresh");
    }

    @Test
    void refreshWithoutCookieReturns401() throws Exception {
        when(refreshCookieService.read(any(HttpServletRequest.class))).thenReturn(null);

        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Refresh token is missing"));

        verify(refreshCookieService).validateOrigin(any(HttpServletRequest.class));
        verify(authService, never()).refresh(any());
    }

    @Test
    void logoutValidatesOriginRevokesAndClearsCookie() throws Exception {
        when(refreshCookieService.read(any(HttpServletRequest.class))).thenReturn("refresh-token");
        when(refreshCookieService.clear())
                .thenReturn(ResponseCookie.from("refresh_token", "")
                        .httpOnly(true).sameSite("Strict").path("/api/auth").maxAge(0).build());

        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        org.hamcrest.Matchers.containsString("Max-Age=0")));

        verify(refreshCookieService).validateOrigin(any(HttpServletRequest.class));
        verify(authService).logout("refresh-token");
    }
}
