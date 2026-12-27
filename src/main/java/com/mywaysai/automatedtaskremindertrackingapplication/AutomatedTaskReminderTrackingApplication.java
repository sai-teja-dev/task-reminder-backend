package com.mywaysai.automatedtaskremindertrackingapplication;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Accounts are handled by AccountService, so Spring's generated default user is not wanted.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class AutomatedTaskReminderTrackingApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutomatedTaskReminderTrackingApplication.class, args);
	}

}




//sample for postman request
//{
//	  "title": "Finish Monthly Report================ORACLE BANKING",
//	  "description": "Prepare and upload the CSV report    *************92ORACLE BANKING",
//	  "dueDate": "2025-11-25T07:56:00",
//	  "reminderEmail": "madhuritakekar1@gmail.com",
//	  "reminderMinutesBefore": 30
//	}
