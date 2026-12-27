package com.mywaysai.automatedtaskremindertrackingapplication.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.mywaysai.automatedtaskremindertrackingapplication.dto.CreateTaskRequest;
import com.mywaysai.automatedtaskremindertrackingapplication.dto.TaskDto;
import com.mywaysai.automatedtaskremindertrackingapplication.dto.UpdateTaskRequest;
import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;
import com.mywaysai.automatedtaskremindertrackingapplication.security.CurrentUser;
import com.mywaysai.automatedtaskremindertrackingapplication.service.TaskService;

import java.util.List;

@RestController
@RequestMapping("/tasks")
public class TaskController {
    private final TaskService service;
    public TaskController(TaskService service) { this.service = service; }

    @PostMapping("/add")
    public ResponseEntity<TaskDto> addTask(@AuthenticationPrincipal CurrentUser user, @RequestBody CreateTaskRequest req) {
        Task t = new Task();
        t.setTitle(req.title);
        t.setDescription(req.description);
        t.setDueDate(req.dueDate);
        t.setReminderEmail(req.reminderEmail);
        if (req.reminderMinutesBefore != null) t.setReminderMinutesBefore(req.reminderMinutesBefore);
        return ResponseEntity.ok(TaskDto.from(service.addTask(CurrentUser.idOf(user), t)));
    }

    @GetMapping("/list")
    public ResponseEntity<List<TaskDto>> list(@AuthenticationPrincipal CurrentUser user) {
        return ResponseEntity.ok(service.listAll(CurrentUser.idOf(user)).stream().map(TaskDto::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskDto> get(@AuthenticationPrincipal CurrentUser user, @PathVariable("id") Long id) {
        return ResponseEntity.ok(TaskDto.from(service.get(CurrentUser.idOf(user), id)));
    }

    @PutMapping("/update")
    public ResponseEntity<TaskDto> update(@AuthenticationPrincipal CurrentUser user, @RequestBody UpdateTaskRequest req) {
        return ResponseEntity.ok(TaskDto.from(service.updateTask(CurrentUser.idOf(user), req)));
    }

    @PutMapping("/complete/{id}")
    public ResponseEntity<TaskDto> complete(@AuthenticationPrincipal CurrentUser user, @PathVariable("id") Long id) {
        return ResponseEntity.ok(TaskDto.from(service.markCompleted(CurrentUser.idOf(user), id)));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal CurrentUser user, @PathVariable("id") Long id) {
        service.delete(CurrentUser.idOf(user), id);
        return ResponseEntity.noContent().build();
    }
}
