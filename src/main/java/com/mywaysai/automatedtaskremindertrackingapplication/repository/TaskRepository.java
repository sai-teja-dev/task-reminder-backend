package com.mywaysai.automatedtaskremindertrackingapplication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Code that serves a user's request must go through TaskAccess, which applies the owner.
 * The queries without an owner are for the reminder scheduler.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByUserIdOrderById(UUID userId);

    Optional<Task> findByIdAndUserId(Long id, UUID userId);

    List<Task> findByCompletedFalseAndDueDateNotNullAndReminderSentAtIsNull();

    /** Does nothing if the task was rescheduled while its reminder was being sent. */
    @Transactional
    @Modifying
    @Query("""
            update Task t set t.reminderSentAt = :sentAt
            where t.id = :id and t.dueDate = :dueDate and t.reminderMinutesBefore = :minutesBefore""")
    int markReminderSent(Long id, LocalDateTime dueDate, int minutesBefore, LocalDateTime sentAt);

    @Transactional
    @Modifying
    @Query("update Task t set t.user.id = :ownerId where t.user is null")
    int assignOwnerlessTasksTo(UUID ownerId);
}
