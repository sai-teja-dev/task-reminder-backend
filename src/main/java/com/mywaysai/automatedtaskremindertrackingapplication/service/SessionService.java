package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.User;
import com.mywaysai.automatedtaskremindertrackingapplication.entity.UserSession;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.UserSessionRepository;
import com.mywaysai.automatedtaskremindertrackingapplication.security.CurrentUser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class SessionService {
    private static final Duration RENEW_AFTER = Duration.ofDays(1);

    private final UserSessionRepository repo;
    private final Duration lifetime;
    private final SecureRandom random = new SecureRandom();

    public SessionService(UserSessionRepository repo, @Value("${alertme.session.lifetime}") Duration lifetime) {
        this.repo = repo;
        this.lifetime = lifetime;
    }

    /** renewed: the expiry was extended, so the browser's cookie must be extended too. */
    public record ActiveSession(CurrentUser user, boolean renewed) {}

    /** Returns the secret for the cookie. It is not stored and cannot be read again. */
    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant now = Instant.now();
        UserSession s = new UserSession();
        s.setUser(user);
        s.setTokenHash(hash(token));
        s.setCreatedAt(now);
        s.setLastSeenAt(now);
        s.setExpiresAt(now.plus(lifetime));
        repo.save(s);
        return token;
    }

    @Transactional
    public Optional<ActiveSession> authenticate(String token) {
        Instant now = Instant.now();
        return repo.findActive(hash(token), now).map(s -> {
            boolean renew = s.getLastSeenAt().isBefore(now.minus(RENEW_AFTER));
            if (renew) {
                s.setLastSeenAt(now);
                s.setExpiresAt(now.plus(lifetime));
            }
            return new ActiveSession(new CurrentUser(s.getUser().getId(), s.getUser().getEmail()), renew);
        });
    }

    @Transactional
    public void end(String token) { repo.deleteByTokenHash(hash(token)); }

    @Transactional
    public void endAllOf(UUID userId) { repo.deleteAllOfUser(userId); }

    @Transactional
    @Scheduled(cron = "0 0 3 * * *")
    public void deleteExpired() { repo.deleteExpiredBefore(Instant.now()); }

    // A plain hash is enough here: the token is 256 random bits, so it cannot be guessed from the hash.
    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
