package com.mywaysai.automatedtaskremindertrackingapplication.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public, so that a ping service can keep the free Render instance awake: reminders are not sent while it sleeps. */
@RestController
public class HealthController {

    @GetMapping("/health")
    public String health() { return "ok"; }
}
