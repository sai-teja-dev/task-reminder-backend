package com.mywaysai.automatedtaskremindertrackingapplication.security;

import java.util.UUID;

/** The signed-in user, taken only from the session cookie. */
public record CurrentUser(UUID id, String email) {
    public static UUID idOf(CurrentUser user) { return user == null ? null : user.id(); }
}
