package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.mywaysai.automatedtaskremindertrackingapplication.dto.UpdateTaskRequest;
import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.TaskRepository;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.UserRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Every method takes the signed-in user's id, which is null only while ownership is not enforced. */
@Service
public class TaskService {

    private final TaskRepository repo;
    private final TaskAccess access;
    private final UserRepository users;
    private final SchedulerService schedulerService;
    private final EmailService emailService;

    public TaskService(TaskRepository repo, TaskAccess access, UserRepository users,
                       SchedulerService schedulerService, EmailService emailService) {
        this.repo = repo;
        this.access = access;
        this.users = users;
        this.schedulerService = schedulerService;
        this.emailService = emailService;
    }

    public Task addTask(UUID userId, Task t) {
        if (userId != null) t.setUser(users.getReferenceById(userId));
        Task saved = repo.save(t);

        // 1. Confirm by email
        if (saved.getReminderEmail() != null && !saved.getReminderEmail().isBlank()) {
            String subject = "Task Created: " + saved.getTitle();
            String body = "Your task has been created.\n\n" +
                    "Title: " + saved.getTitle() + "\n" +
                    "Description: " + saved.getDescription() + "\n" +
                    "Due Date: " + saved.getDueDate() + "\n" +
                    "Reminder Before: " + saved.getReminderMinutesBefore() + " mins";
            emailService.sendSimpleMail(saved.getReminderEmail(), subject, body);
        }

        // 2. Schedule the reminder
        schedulerService.scheduleReminderForTask(saved);

        return saved;
    }

    public List<Task> listAll(UUID userId) {
        return access.all(userId);
    }

    public Task get(UUID userId, Long id) {
        return access.get(userId, id);
    }

    @Transactional
    public Task updateTask(UUID userId, UpdateTaskRequest updated) {
        Task t = access.get(userId, updated.id);
        boolean reminderChanged = !Objects.equals(t.getDueDate(), updated.dueDate)
                || t.getReminderMinutesBefore() != updated.reminderMinutesBefore
                || !Objects.equals(t.getReminderEmail(), updated.reminderEmail);
        t.setTitle(updated.title);
        t.setDescription(updated.description);
        t.setDueDate(updated.dueDate);
        t.setReminderEmail(updated.reminderEmail);
        t.setReminderMinutesBefore(updated.reminderMinutesBefore);
        t.setVisits(updated.visits);
        if (reminderChanged) t.setReminderSentAt(null);
        afterCommit(() -> schedulerService.scheduleReminderForTask(t));
        return t;
    }

    /** The Schedule button: sends the reminder again even if it was already sent. */
    @Transactional
    public void scheduleReminder(UUID userId, Long id) {
        Task t = access.get(userId, id);
        t.setReminderSentAt(null);
        afterCommit(() -> schedulerService.scheduleReminderForTask(t));
    }

    @Transactional
    public Task markCompleted(UUID userId, Long id) {
        Task t = access.get(userId, id);
        t.setCompleted(true);
        t.setCompletedAt(java.time.LocalDateTime.now());
        afterCommit(() -> schedulerService.cancelReminderForTask(id));
        return t;
    }

    @Transactional
    public void delete(UUID userId, Long id) {
        repo.delete(access.get(userId, id));
        afterCommit(() -> schedulerService.cancelReminderForTask(id));
    }

    /** An overdue reminder is sent at once on another thread, which must see the saved task. */
    private static void afterCommit(Runnable work) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { work.run(); }
        });
    }
}
