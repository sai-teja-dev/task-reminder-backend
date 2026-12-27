package com.mywaysai.automatedtaskremindertrackingapplication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.PasswordResetCode;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {
    long countByUserIdAndCreatedAtAfter(UUID userId, Instant time);

    Optional<PasswordResetCode> findFirstByUserIdAndUsedAtIsNullAndExpiresAtAfterOrderByIdDesc(UUID userId, Instant now);

    @Modifying
    @Query("update PasswordResetCode c set c.usedAt = :now where c.user.id = :userId and c.usedAt is null")
    void cancelAllOfUser(UUID userId, Instant now);

    @Modifying
    @Query("delete from PasswordResetCode c where c.createdAt < :time")
    void deleteCreatedBefore(Instant time);
}
