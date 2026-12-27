package com.mywaysai.automatedtaskremindertrackingapplication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "password_reset_codes")
@Getter
@Setter
public class PasswordResetCode {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String codeHash;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant usedAt; // also set when a newer code replaces this one
    private int attempts;
}
