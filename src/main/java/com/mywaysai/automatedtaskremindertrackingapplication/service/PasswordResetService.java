package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.PasswordResetCode;
import com.mywaysai.automatedtaskremindertrackingapplication.entity.User;
import com.mywaysai.automatedtaskremindertrackingapplication.exception.ApiException;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.PasswordResetCodeRepository;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.UserRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private static final Duration VALID_FOR = Duration.ofMinutes(10);
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_CODES_PER_HOUR = 3;
    private static final int MAX_CODES_PER_DAY = 10;

    private final UserRepository users;
    private final PasswordResetCodeRepository codes;
    private final SessionService sessions;
    private final EmailService emails;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final ThreadPoolTaskExecutor accountEmailExecutor;
    private final TransactionTemplate tx;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository users, PasswordResetCodeRepository codes, SessionService sessions,
            EmailService emails, PasswordEncoder encoder, PasswordPolicy policy,
            ThreadPoolTaskExecutor accountEmailExecutor, TransactionTemplate tx) {
        this.users = users;
        this.codes = codes;
        this.sessions = sessions;
        this.emails = emails;
        this.encoder = encoder;
        this.policy = policy;
        this.accountEmailExecutor = accountEmailExecutor;
        this.tx = tx;
    }

    /** Never tells the caller whether the account exists. */
    public void requestCode(String rawEmail) {
        String email = AccountService.normalize(rawEmail);
        inBackground(() -> {
            String code = tx.execute(status -> createCode(email));
            if (code == null) return;
            boolean sent = emails.sendSimpleMail(email, "Your AlertMe password reset code",
                    "Your password reset code is " + code + "\n\n"
                    + "It works once and expires in " + VALID_FOR.toMinutes() + " minutes.\n\n"
                    + "If you did not ask to reset your password, you can ignore this email.");
            if (!sent) log.error("A password reset code could not be sent");
        });
    }

    /** Returns null if there is no such account or it has asked for too many codes. */
    private String createCode(String email) {
        User user = users.findByEmailForUpdate(email).orElse(null);
        if (user == null) return null;
        Instant now = Instant.now();
        if (codes.countByUserIdAndCreatedAtAfter(user.getId(), now.minus(Duration.ofHours(1))) >= MAX_CODES_PER_HOUR
                || codes.countByUserIdAndCreatedAtAfter(user.getId(), now.minus(Duration.ofDays(1))) >= MAX_CODES_PER_DAY) {
            log.warn("Password reset code limit reached for user {}", user.getId());
            return null;
        }
        codes.cancelAllOfUser(user.getId(), now);
        String code = "%06d".formatted(random.nextInt(1_000_000));
        PasswordResetCode c = new PasswordResetCode();
        c.setUser(user);
        // Hashed like a password: with only a million possible codes, a fast hash could be reversed.
        c.setCodeHash(encoder.encode(code));
        c.setCreatedAt(now);
        c.setExpiresAt(now.plus(VALID_FOR));
        codes.save(c);
        return code;
    }

    public void reset(String rawEmail, String rawCode, String newPassword) {
        String email = AccountService.normalize(rawEmail);
        String code = rawCode.replaceAll("\\s", "");
        policy.check(newPassword, email);
        // The result is returned rather than thrown, so that a failed attempt is saved.
        boolean changed = Boolean.TRUE.equals(tx.execute(status -> tryReset(email, code, newPassword)));
        if (!changed) throw new ApiException(HttpStatus.BAD_REQUEST, "The code is incorrect or has expired");
        inBackground(() -> emails.sendSimpleMail(email, "Your AlertMe password was changed",
                "Your AlertMe password was just changed, and all devices were logged out.\n\n"
                + "If this was not you, reset your password again from the login page."));
    }

    private boolean tryReset(String email, String code, String newPassword) {
        User user = users.findByEmailForUpdate(email).orElse(null);
        if (user == null) return false;
        Instant now = Instant.now();
        PasswordResetCode c = codes
                .findFirstByUserIdAndUsedAtIsNullAndExpiresAtAfterOrderByIdDesc(user.getId(), now).orElse(null);
        if (c == null || c.getAttempts() >= MAX_ATTEMPTS) return false;
        c.setAttempts(c.getAttempts() + 1);
        if (!encoder.matches(code, c.getCodeHash())) return false;
        c.setUsedAt(now);
        user.setPasswordHash(encoder.encode(newPassword));
        user.setFailedLogins(0);
        user.setLockedUntil(null);
        sessions.endAllOf(user.getId());
        return true;
    }

    private void inBackground(Runnable work) {
        try {
            accountEmailExecutor.execute(work);
        } catch (TaskRejectedException e) {
            log.error("Too many account emails are waiting; one was dropped");
        }
    }

    @Scheduled(cron = "0 10 3 * * *")
    public void deleteOldCodes() {
        // Kept for a while after they expire, because the hourly and daily limits count them.
        tx.executeWithoutResult(status -> codes.deleteCreatedBefore(Instant.now().minus(Duration.ofDays(2))));
    }
}
