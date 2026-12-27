package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.User;
import com.mywaysai.automatedtaskremindertrackingapplication.exception.ApiException;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.UserRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class AccountService {
    private static final int FREE_ATTEMPTS = 5;
    private static final Duration MAX_LOCK = Duration.ofMinutes(15);

    private final UserRepository users;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final String unknownUserHash;

    public AccountService(UserRepository users, SessionService sessions, PasswordEncoder encoder, PasswordPolicy policy) {
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.policy = policy;
        this.unknownUserHash = encoder.encode("no such user");
    }

    static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    public User register(String rawEmail, String password) {
        String email = normalize(rawEmail);
        policy.check(password, email);
        if (users.existsByEmail(email)) throw emailTaken();
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(password));
        try {
            return users.save(user);
        } catch (DataIntegrityViolationException e) { // two sign-ups with the same email at once
            throw emailTaken();
        }
    }

    /** Returns the secret for the session cookie. */
    @Transactional(noRollbackFor = ApiException.class) // failed attempts must be saved
    public String login(String rawEmail, String password) {
        User user = users.findByEmailForUpdate(normalize(rawEmail)).orElse(null);
        if (user == null) {
            encoder.matches(password, unknownUserHash); // take as long as for a real account
            throw loginFailed();
        }
        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Wait a few minutes, or reset your password");
        }
        if (!encoder.matches(password, user.getPasswordHash())) {
            user.setFailedLogins(user.getFailedLogins() + 1);
            user.setLockedUntil(lockAfter(user.getFailedLogins(), now));
            throw loginFailed();
        }
        user.setFailedLogins(0);
        user.setLockedUntil(null);
        return sessions.create(user);
    }

    /** 30 seconds after the 5th failure in a row, doubling with each further failure up to 15 minutes. */
    private static Instant lockAfter(int failures, Instant now) {
        if (failures < FREE_ATTEMPTS) return null;
        Duration lock = Duration.ofSeconds(30L << Math.min(failures - FREE_ATTEMPTS, 10));
        return now.plus(lock.compareTo(MAX_LOCK) > 0 ? MAX_LOCK : lock);
    }

    private static ApiException loginFailed() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT,
                "An account with this email already exists. Log in, or reset your password");
    }
}
