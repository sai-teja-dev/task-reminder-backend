package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.mywaysai.automatedtaskremindertrackingapplication.exception.ApiException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PasswordPolicy {
    static final int MIN_LENGTH = 10;
    static final int MAX_LENGTH = 128;

    private final Set<String> common;

    public PasswordPolicy() throws IOException {
        common = new ClassPathResource("common-passwords.txt").getContentAsString(StandardCharsets.UTF_8)
                .lines().map(String::trim).filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .collect(Collectors.toUnmodifiableSet());
    }

    public void check(String password, String email) {
        if (password.length() < MIN_LENGTH)
            throw invalid("Use at least " + MIN_LENGTH + " characters for your password");
        if (password.length() > MAX_LENGTH)
            throw invalid("Use at most " + MAX_LENGTH + " characters for your password");
        String lower = password.toLowerCase(Locale.ROOT);
        if (lower.equals(email) || common.contains(lower) || lower.chars().distinct().count() < 4)
            throw invalid("This password is too easy to guess. Choose a different one");
    }

    private static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST, message); }
}
