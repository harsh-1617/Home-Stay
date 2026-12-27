package com.homestay.service;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefreshCookieServiceTest {

    private static final String FRONTEND_URL = "https://home-stay-nu.vercel.app";

    @Test
    void devCookieIsHttpOnlyStrictPathScopedAndNotSecure() {
        RefreshCookieService service = new RefreshCookieService(
                "http://localhost:5173", false, 7, new MockEnvironment());

        ResponseCookie cookie = service.create("raw-token");

        assertTrue(cookie.isHttpOnly());
        assertFalse(cookie.isSecure());
        assertEquals("Strict", cookie.getSameSite());
        assertEquals("/api/auth", cookie.getPath());
        assertEquals(Duration.ofDays(7), cookie.getMaxAge());
        assertEquals("raw-token", cookie.getValue());
    }

    @Test
    void prodCookieForcesSecureEvenIfPropertySaysFalse() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("prod");
        RefreshCookieService service = new RefreshCookieService(FRONTEND_URL, false, 7, environment);

        ResponseCookie cookie = service.create("raw-token");
        ResponseCookie cleared = service.clear();

        assertTrue(cookie.isSecure());
        assertTrue(cleared.isSecure());
        assertEquals(Duration.ZERO, cleared.getMaxAge());
        assertEquals("/api/auth", cleared.getPath());
    }

    @Test
    void readsRefreshCookieOrReturnsNull() {
        RefreshCookieService service = new RefreshCookieService(
                "http://localhost:5173", false, 7, new MockEnvironment());
        MockHttpServletRequest withCookie = new MockHttpServletRequest();
        withCookie.setCookies(new Cookie("other", "x"), new Cookie("refresh_token", "raw-token"));

        assertEquals("raw-token", service.read(withCookie));
        assertNull(service.read(new MockHttpServletRequest()));
    }

    @Test
    void prodValidatesOriginAndRefererAgainstFrontendUrl() {
        RefreshCookieService service = prodService();

        service.validateOrigin(requestWithOrigin(FRONTEND_URL));
        service.validateOrigin(requestWithReferer(FRONTEND_URL + "/account?tab=1"));
        service.validateOrigin(new MockHttpServletRequest());

        assertForbidden(() -> service.validateOrigin(requestWithOrigin("https://evil.example")));
        assertForbidden(() -> service.validateOrigin(requestWithOrigin(FRONTEND_URL + ".evil.example")));
        assertForbidden(() -> service.validateOrigin(requestWithReferer("https://home-stay-nu.vercel.app.evil.example/x")));
        assertForbidden(() -> service.validateOrigin(requestWithOrigin("null")));
    }

    @Test
    void devDoesNotEnforceOriginHeader() {
        RefreshCookieService service = new RefreshCookieService(
                "http://localhost:5173", false, 7, new MockEnvironment());

        service.validateOrigin(requestWithOrigin("https://evil.example"));
    }

    private RefreshCookieService prodService() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("prod");
        return new RefreshCookieService(FRONTEND_URL, false, 7, environment);
    }

    private MockHttpServletRequest requestWithOrigin(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ORIGIN, origin);
        return request;
    }

    private MockHttpServletRequest requestWithReferer(String referer) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.REFERER, referer);
        return request;
    }

    private void assertForbidden(Runnable action) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }
}
