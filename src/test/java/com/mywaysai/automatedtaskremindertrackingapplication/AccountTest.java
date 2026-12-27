package com.mywaysai.automatedtaskremindertrackingapplication;

import com.mywaysai.automatedtaskremindertrackingapplication.service.SessionService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountTest extends ApiTest {
    static final String EMAIL = "dana@example.com", NEW_PASSWORD = "a brand new password";

    @Autowired SessionService sessions;

    void expectSignedIn(Cookie session, boolean signedIn) throws Exception {
        send(get("/auth/me"), session, null).andExpect(signedIn ? status().isOk() : status().isUnauthorized());
    }

    // --- register and log in

    @Test
    void registerThenLogInWithAnyEmailCase() throws Exception {
        register("  Dana@Example.com ");
        Cookie c = login("DANA@example.com", PASSWORD).andExpect(status().isNoContent())
                .andExpect(cookie().httpOnly(COOKIE, true)).andExpect(cookie().secure(COOKIE, true))
                .andExpect(cookie().path(COOKIE, "/")).andExpect(cookie().maxAge(COOKIE, 30 * 24 * 3600))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")))
                .andReturn().getResponse().getCookie(COOKIE);
        send(get("/auth/me"), c, null).andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void passwordsAndTokensAreNotStoredInTheClear() throws Exception {
        Cookie c = session(EMAIL);
        assertThat(db.queryForObject("select password_hash from users where email = ?", String.class, EMAIL))
                .startsWith("{argon2id}$argon2id$").doesNotContain(PASSWORD);
        assertThat(db.queryForObject("select token_hash from user_sessions", String.class)).isNotEqualTo(c.getValue());
    }

    @Test
    void refusesBadSignUps() throws Exception {
        register(EMAIL);
        send(post("/auth/register"), null, Map.of("email", "DANA@example.com", "password", PASSWORD))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").isNotEmpty());
        for (String bad : new String[] {"short", "password123", "aaaaaaaaaaaa", "x".repeat(200)})
            send(post("/auth/register"), null, Map.of("email", "new@example.com", "password", bad)).andExpect(status().isBadRequest());
        send(post("/auth/register"), null, Map.of("email", "not an email", "password", PASSWORD))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Enter a valid email address"));
        send(post("/auth/register"), null, Map.of()).andExpect(status().isBadRequest());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        register(EMAIL);
        String wrong = login(EMAIL, "wrong password").andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String unknown = login("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat(wrong).isEqualTo(unknown);
    }

    @Test
    void repeatedWrongPasswordsLockTheAccountForAWhile() throws Exception {
        register(EMAIL);
        for (int i = 0; i < 5; i++) login(EMAIL, "wrong password").andExpect(status().isUnauthorized());
        login(EMAIL, PASSWORD).andExpect(status().isTooManyRequests());
        db.update("update users set locked_until = now() - interval '1 second'");
        login(EMAIL, PASSWORD).andExpect(status().isNoContent());
        assertThat(db.queryForObject("select failed_logins from users where email = ?", Integer.class, EMAIL)).isZero();
    }

    // --- staying signed in

    @Test
    void sessionIsExtendedByVisitsAndEndsAfterThirtyDaysWithout() throws Exception {
        Cookie c = session(EMAIL);
        send(get("/auth/me"), c, null).andExpect(cookie().doesNotExist(COOKIE));

        db.update("update user_sessions set last_seen_at = now() - interval '20 days', expires_at = now() + interval '10 days'");
        send(get("/auth/me"), c, null).andExpect(status().isOk()).andExpect(cookie().value(COOKIE, c.getValue()));
        assertThat(db.queryForObject("select expires_at > now() + interval '29 days' from user_sessions", Boolean.class)).isTrue();

        db.update("update user_sessions set expires_at = now() - interval '1 second'");
        expectSignedIn(c, false);
        sessions.deleteExpired();
        assertThat(db.queryForObject("select count(*) from user_sessions", Integer.class)).isZero();
    }

    @Test
    void logoutEndsOnlyThisBrowser() throws Exception {
        Cookie laptop = session(EMAIL);
        Cookie phone = login(EMAIL, PASSWORD).andReturn().getResponse().getCookie(COOKIE);
        send(post("/auth/logout"), laptop, null).andExpect(status().isNoContent()).andExpect(cookie().maxAge(COOKIE, 0));
        expectSignedIn(laptop, false);
        expectSignedIn(phone, true);
    }

    // --- password reset

    void askForCode(String email) throws Exception {
        send(post("/auth/forgot-password"), null, Map.of("email", email)).andExpect(status().isOk());
    }

    /** Waits for the nth reset email and returns its code. */
    String code(int n) {
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emails, timeout(5000).times(n)).sendSimpleMail(eq(EMAIL), contains("reset code"), body.capture());
        Matcher m = Pattern.compile("\\b\\d{6}\\b").matcher(body.getValue());
        assertThat(m.find()).isTrue();
        return m.group();
    }

    org.springframework.test.web.servlet.ResultActions reset(String code, String password) throws Exception {
        return send(post("/auth/reset-password"), null, Map.of("email", EMAIL, "code", code, "newPassword", password));
    }

    static String wrong(String code) { return code.equals("000000") ? "000001" : "000000"; }

    @Test
    void resetChangesThePasswordAndSignsOutEveryDevice() throws Exception {
        Cookie old = session(EMAIL);
        for (int i = 0; i < 5; i++) login(EMAIL, "wrong password");
        askForCode(EMAIL);
        String code = code(1);
        reset(code.substring(0, 3) + " " + code.substring(3), NEW_PASSWORD).andExpect(status().isNoContent());

        expectSignedIn(old, false);
        login(EMAIL, PASSWORD).andExpect(status().isUnauthorized());
        login(EMAIL, NEW_PASSWORD).andExpect(status().isNoContent());
        verify(emails, timeout(5000)).sendSimpleMail(eq(EMAIL), contains("password was changed"), any());
        reset(code, "another new password").andExpect(status().isBadRequest()); // one use only
    }

    @Test
    void refusesExpiredReplacedAndGuessedCodes() throws Exception {
        register(EMAIL);
        askForCode(EMAIL);
        String first = code(1);
        askForCode(EMAIL);
        String second = code(2);
        if (!first.equals(second)) reset(first, NEW_PASSWORD).andExpect(status().isBadRequest());
        for (int i = 0; i < 5; i++) reset(wrong(second), NEW_PASSWORD).andExpect(status().isBadRequest());
        reset(second, NEW_PASSWORD).andExpect(status().isBadRequest()); // too many guesses

        askForCode(EMAIL);
        String third = code(3);
        db.update("update password_reset_codes set expires_at = now() - interval '1 second'");
        reset(third, NEW_PASSWORD).andExpect(status().isBadRequest());
        login(EMAIL, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void aWeakNewPasswordDoesNotUseUpTheCode() throws Exception {
        register(EMAIL);
        askForCode(EMAIL);
        String code = code(1);
        reset(code, "short").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("at least")));
        reset(code, NEW_PASSWORD).andExpect(status().isNoContent());
        // Sent in the background; without waiting, it could be counted in the next test.
        verify(emails, timeout(5000)).sendSimpleMail(eq(EMAIL), contains("password was changed"), any());
    }

    @Test
    void sendsAtMostThreeCodesAnHourAndNoneToStrangers() throws Exception {
        register(EMAIL);
        for (int i = 0; i < 5; i++) askForCode(EMAIL);
        askForCode("stranger@example.com");
        code(3);
        verify(emails, after(700).times(3)).sendSimpleMail(any(), any(), any());
    }
}
