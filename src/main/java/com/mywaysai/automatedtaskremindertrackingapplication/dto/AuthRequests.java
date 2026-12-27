package com.mywaysai.automatedtaskremindertrackingapplication.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {}

    private static final String EMAIL = "Enter a valid email address";

    // Email fields are trimmed by the record constructors before they are validated.

    public record Register(@NotBlank(message = EMAIL) @Email(message = EMAIL) @Size(max = 254, message = EMAIL) String email,
                           @NotNull(message = "Enter a password") String password) {
        public Register { email = trim(email); }
    }

    public record Login(@NotBlank(message = EMAIL) String email,
                        @NotNull(message = "Enter your password") @Size(max = 128, message = "Email or password is incorrect") String password) {
        public Login { email = trim(email); }
    }

    public record ForgotPassword(@NotBlank(message = EMAIL) @Email(message = EMAIL) @Size(max = 254, message = EMAIL) String email) {
        public ForgotPassword { email = trim(email); }
    }

    public record ResetPassword(@NotBlank(message = EMAIL) String email,
                                @NotBlank(message = "Enter the code from the email") @Size(max = 20, message = "The code is incorrect or has expired") String code,
                                @NotNull(message = "Enter a new password") String newPassword) {
        public ResetPassword { email = trim(email); }
    }

    private static String trim(String s) { return s == null ? null : s.trim(); }
}
