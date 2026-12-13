package com.lifelink.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Writes/reads the two cookies the refresh flow relies on. The refresh
 * token itself is HttpOnly and scoped to /api/v1/auth, so it's never
 * exposed to page JS and never sent on ordinary API calls. The CSRF
 * cookie is deliberately readable by JS - that's the point of a
 * double-submit check - and scoped to "/" since every page needs it.
 */
@Component
public class RefreshCookieSupport {

    private static final String REFRESH_COOKIE = "refreshToken";
    private static final String CSRF_COOKIE = "csrfToken";
    private static final String AUTH_PATH = "/api/v1/auth";

    @Value("${app.cookie.secure}")
    private boolean secureCookies;

    public void setCookies(HttpServletResponse response, String rawRefreshToken, String csrfToken, long maxAgeMs) {
        Duration maxAge = Duration.ofMillis(maxAgeMs);

        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, rawRefreshToken)
                .httpOnly(true).secure(secureCookies).sameSite("Strict").path(AUTH_PATH).maxAge(maxAge).build()
                .toString());

        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(CSRF_COOKIE, csrfToken)
                .httpOnly(false).secure(secureCookies).sameSite("Strict").path("/").maxAge(maxAge).build()
                .toString());
    }

    public void clearCookies(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true).secure(secureCookies).sameSite("Strict").path(AUTH_PATH).maxAge(0).build()
                .toString());

        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(CSRF_COOKIE, "")
                .httpOnly(false).secure(secureCookies).sameSite("Strict").path("/").maxAge(0).build()
                .toString());
    }

    public Optional<String> readRefreshToken(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }
        for (Cookie cookie : request.getCookies()) {
            if (REFRESH_COOKIE.equals(cookie.getName())) {
                return Optional.ofNullable(cookie.getValue());
            }
        }
        return Optional.empty();
    }
}
