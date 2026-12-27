package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;
import com.mywaysai.automatedtaskremindertrackingapplication.entity.User;
import com.mywaysai.automatedtaskremindertrackingapplication.exception.ApiException;
import com.mywaysai.automatedtaskremindertrackingapplication.repository.TaskRepository;

import java.util.List;
import java.util.UUID;

/**
 * The only way for a user's request to reach tasks. When ownership is enforced, a task that belongs
 * to someone else is treated exactly like one that does not exist.
 */
@Component
public class TaskAccess {
    private static final Logger log = LoggerFactory.getLogger(TaskAccess.class);

    private final TaskRepository repo;
    private final boolean enforced;

    public TaskAccess(TaskRepository repo, @Value("${alertme.ownership.enforced}") boolean enforced) {
        this.repo = repo;
        this.enforced = enforced;
    }

    public List<Task> all(UUID userId) {
        return enforced ? repo.findByUserIdOrderById(userId) : repo.findAll(Sort.by("id"));
    }

    public Task get(UUID userId, Long taskId) {
        if (taskId == null) throw ApiException.taskNotFound();
        return (enforced ? repo.findByIdAndUserId(taskId, userId) : repo.findById(taskId))
                .orElseThrow(ApiException::taskNotFound);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void assignOldTasks() {
        if (!enforced) {
            log.warn("OWNERSHIP_ENFORCED is off: everyone can see everyone's tasks");
            return;
        }
        int count = repo.assignOwnerlessTasksTo(User.LEGACY_ID);
        if (count > 0) log.info("Assigned {} tasks without an owner to the legacy account", count);
    }
}
