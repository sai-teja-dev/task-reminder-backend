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

    /** Returns whether Resend accepted the email. */
    public boolean sendSimpleMail(String to, String subject, String body) {
        try {

            CreateEmailOptions params = CreateEmailOptions.builder()
                    .from("AlertMe <reminder@alertme.online>")
                    .to(to)
                    .subject(subject)
                    .text(body)
                    .build();

            var response = resend.emails().send(params);

            System.out.println(
                    "Email sent successfully. Resend ID: " + response.getId()
            );
            return true;

        } catch (Exception e) {

            System.err.println("Failed to send email through Resend:");
            e.printStackTrace();
            return false;
        }
    }
}