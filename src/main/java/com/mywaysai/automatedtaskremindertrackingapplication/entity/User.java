package com.mywaysai.automatedtaskremindertrackingapplication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    /** Owns the tasks created before accounts existed. Created by migration V3. */
    public static final UUID LEGACY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    public enum AccountType { USER, LEGACY }

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String email; // always trimmed and lower case
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private AccountType accountType = AccountType.USER;

    private int failedLogins;
    private Instant lockedUntil;
    private Instant createdAt = Instant.now();
}
