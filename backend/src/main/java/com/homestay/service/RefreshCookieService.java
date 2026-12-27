package com.homestay.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Duration;

@Service
public class RefreshCookieService {

    public static final String COOKIE_NAME = "refresh_token";
    private static final String COOKIE_PATH = "/api/auth";

    private final String frontendUrl;
    private final boolean secureCookie;
    private final long refreshDays;
    private final boolean prodProfile;

    public RefreshCookieService(@Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                                @Value("${app.auth.cookie-secure:true}") boolean secureCookie,
                                @Value("${jwt.refresh-days:7}") long refreshDays,
                                Environment environment) {
        this.frontendUrl = frontendUrl;
        this.secureCookie = secureCookie;
        this.refreshDays = refreshDays;
        this.prodProfile = environment.acceptsProfiles(Profiles.of("prod"));
    }

    public ResponseCookie create(String rawToken) {
        return ResponseCookie.from(COOKIE_NAME, rawToken)
                .httpOnly(true)
                .secure(isSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ofDays(refreshDays))
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(isSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }

    public String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public void validateOrigin(HttpServletRequest request) {
        if (!prodProfile) {
            return;
        }
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !origin.isBlank()) {
            if (!matchesFrontend(origin)) {
                throw forbidden();
            }
            return;
        }
        String referer = request.getHeader(HttpHeaders.REFERER);
        if (referer != null && !referer.isBlank() && !matchesFrontend(referer)) {
            throw forbidden();
        }
    }

    private boolean isSecure() {
        // Secure is never allowed to be turned off in production, even by environment override.
        return prodProfile || secureCookie;
    }

    private boolean matchesFrontend(String value) {
        try {
            URI expected = URI.create(frontendUrl);
            URI actual = URI.create(value);
            return expected.getScheme() != null
                    && expected.getHost() != null
                    && expected.getScheme().equalsIgnoreCase(actual.getScheme())
                    && expected.getHost().equalsIgnoreCase(actual.getHost())
                    && effectivePort(expected) == effectivePort(actual);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Origin not allowed");
    }
}
