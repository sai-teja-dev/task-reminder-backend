package com.mywaysai.automatedtaskremindertrackingapplication.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.mywaysai.automatedtaskremindertrackingapplication.service.SessionService;

import java.io.IOException;
import java.util.List;

/** Turns the session cookie into the signed-in user. Created in SecurityConfig. */
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private final SessionService sessions;
    private final SessionCookie cookie;

    public SessionAuthenticationFilter(SessionService sessions, SessionCookie cookie) {
        this.sessions = sessions;
        this.cookie = cookie;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = cookie.read(request);
        if (token != null) {
            sessions.authenticate(token).ifPresent(session -> {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(session.user(), null, List.of()));
                SecurityContextHolder.setContext(context);
                if (session.renewed()) cookie.write(response, token);
            });
        }
        chain.doFilter(request, response);
    }
}
