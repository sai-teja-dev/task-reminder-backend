package com.mywaysai.automatedtaskremindertrackingapplication.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.time.Duration;

@Component
public class SessionCookie {
    private final boolean secure;
    private final Duration lifetime;
    private final String name;

    public SessionCookie(@Value("${alertme.session.cookie-secure}") boolean secure,
                         @Value("${alertme.session.lifetime}") Duration lifetime) {
        this.secure = secure;
        this.lifetime = lifetime;
        // Browsers only accept the __Host- prefix on secure cookies.
        this.name = secure ? "__Host-alertme_session" : "alertme_session";
    }

    public String read(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, name);
        return cookie == null || cookie.getValue().isBlank() ? null : cookie.getValue();
    }

    public void write(HttpServletResponse response, String token) { set(response, token, lifetime); }

    public void clear(HttpServletResponse response) { set(response, "", Duration.ZERO); }

    private void set(HttpServletResponse response, String value, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value)
                .httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(maxAge)
                .build().toString());
    }
}
