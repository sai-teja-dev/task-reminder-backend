package com.mywaysai.automatedtaskremindertrackingapplication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
@Getter
@Setter
public class Task {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    @Column(length = 4000)
    private String description;

    private LocalDateTime dueDate;
    private boolean completed;
    private LocalDateTime completedAt;
    private String reminderEmail; // email to send reminder to
    private int reminderMinutesBefore = 60; // default 60 min before
    private LocalDateTime reminderSentAt; // null until the reminder has been sent

    // visits or tracking count (per doc)
    private Integer visits = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
}
