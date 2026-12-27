package com.mywaysai.automatedtaskremindertrackingapplication.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;
import com.mywaysai.automatedtaskremindertrackingapplication.security.CurrentUser;
import com.mywaysai.automatedtaskremindertrackingapplication.service.TaskService;

@RestController
@RequestMapping("/schedule")
public class ScheduleController {
    private final TaskService taskService;

    public ScheduleController(TaskService taskService) { this.taskService = taskService; }

    @PostMapping("/set/{taskId}")
    public ResponseEntity<String> setSchedule(@AuthenticationPrincipal CurrentUser user, @PathVariable("taskId") Long taskId) {
        taskService.scheduleReminder(CurrentUser.idOf(user), taskId);
        return ResponseEntity.ok("Scheduled (or rescheduled) reminder for task " + taskId);
    }

    @GetMapping("/reminders/{taskId}")
    public ResponseEntity<String> getReminderStatus(@AuthenticationPrincipal CurrentUser user, @PathVariable("taskId") Long taskId) {
        Task t = taskService.get(CurrentUser.idOf(user), taskId);
        return ResponseEntity.ok("Task due: " + t.getDueDate() + ", completed: " + t.isCompleted());
    }
}
