package com.mywaysai.automatedtaskremindertrackingapplication.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.mywaysai.automatedtaskremindertrackingapplication.dto.AuthRequests;
import com.mywaysai.automatedtaskremindertrackingapplication.security.CurrentUser;
import com.mywaysai.automatedtaskremindertrackingapplication.security.SessionCookie;
import com.mywaysai.automatedtaskremindertrackingapplication.service.AccountService;
import com.mywaysai.automatedtaskremindertrackingapplication.service.PasswordResetService;
import com.mywaysai.automatedtaskremindertrackingapplication.service.SessionService;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AccountService accounts;
    private final PasswordResetService passwordResets;
    private final SessionService sessions;
    private final SessionCookie cookie;

    public AuthController(AccountService accounts, PasswordResetService passwordResets,
                          SessionService sessions, SessionCookie cookie) {
        this.accounts = accounts;
        this.passwordResets = passwordResets;
        this.sessions = sessions;
        this.cookie = cookie;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody AuthRequests.Register req) {
        String email = accounts.register(req.email(), req.password()).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("email", email));
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@Valid @RequestBody AuthRequests.Login req,
                                      HttpServletRequest request, HttpServletResponse response) {
        String token = accounts.login(req.email(), req.password());
        endCurrentSession(request);
        cookie.write(response, token);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        endCurrentSession(request);
        cookie.clear(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public Map<String, String> me(@AuthenticationPrincipal CurrentUser user) {
        return Map.of("email", user.email());
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody AuthRequests.ForgotPassword req) {
        passwordResets.requestCode(req.email());
        return Map.of("message", "If an account exists for this email, we sent a code");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody AuthRequests.ResetPassword req) {
        passwordResets.reset(req.email(), req.code(), req.newPassword());
        return ResponseEntity.noContent().build();
    }

    private void endCurrentSession(HttpServletRequest request) {
        String token = cookie.read(request);
        if (token != null) sessions.end(token);
    }
}
