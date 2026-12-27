package com.mywaysai.automatedtaskremindertrackingapplication.exception;

import org.springframework.http.HttpStatus;

/** An error whose message is safe and useful to show to the person using the app. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }

    /** The same answer for a task that does not exist and a task that belongs to someone else. */
    public static ApiException taskNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Task not found");
    }
}
