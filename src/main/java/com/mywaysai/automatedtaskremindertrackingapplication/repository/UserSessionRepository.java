package com.mywaysai.automatedtaskremindertrackingapplication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.UserSession;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    @Query("select s from UserSession s join fetch s.user where s.tokenHash = :tokenHash and s.expiresAt > :now")
    Optional<UserSession> findActive(String tokenHash, Instant now);

    @Modifying
    @Query("delete from UserSession s where s.tokenHash = :tokenHash")
    void deleteByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from UserSession s where s.user.id = :userId")
    void deleteAllOfUser(UUID userId);

    @Modifying
    @Query("delete from UserSession s where s.expiresAt < :time")
    void deleteExpiredBefore(Instant time);
}
