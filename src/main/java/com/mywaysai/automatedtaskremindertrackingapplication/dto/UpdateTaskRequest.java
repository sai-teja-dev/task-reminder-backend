package com.mywaysai.automatedtaskremindertrackingapplication.dto;

import java.time.LocalDateTime;

public class UpdateTaskRequest {
    public Long id;
    public String title;
    public String description;
    public LocalDateTime dueDate;
    public String reminderEmail;
    public int reminderMinutesBefore = 60;
    public Integer visits = 0;
}
