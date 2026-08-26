package com.mywaysai.automatedtaskremindertrackingapplication.service;

import com.resend.Resend;
import com.resend.services.emails.model.CreateEmailOptions;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final Resend resend;

    public EmailService() {
        String apiKey = System.getenv("RESEND_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY is not configured");
        }

        this.resend = new Resend(apiKey);
    }

    public void sendSimpleMail(String to, String subject, String body) {
        try {

            CreateEmailOptions params = CreateEmailOptions.builder()
                    .from("Task Reminder <onboarding@resend.dev>")
                    .to(to)
                    .subject(subject)
                    .text(body)
                    .build();

            var response = resend.emails().send(params);

            System.out.println(
                    "Email sent successfully. Resend ID: " + response.getId()
            );

        } catch (Exception e) {

            System.err.println("Failed to send email through Resend:");
            e.printStackTrace();
        }
    }
}