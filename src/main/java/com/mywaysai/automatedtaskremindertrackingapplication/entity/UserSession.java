package com.mywaysai.automatedtaskremindertrackingapplication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** One signed-in browser. Only a hash of the cookie's secret is stored. */
@Entity
@Table(name = "user_sessions")
@Getter
@Setter
public class UserSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String tokenHash;
    private Instant createdAt;
    private Instant lastSeenAt;
    private Instant expiresAt;
}
