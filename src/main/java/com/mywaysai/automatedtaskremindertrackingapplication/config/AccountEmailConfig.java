package com.mywaysai.automatedtaskremindertrackingapplication.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class AccountEmailConfig {
    /**
     * Sends password reset emails outside the request, so the response takes equally long whether or
     * not the account exists. Separate from the reminder scheduler, so neither can delay the other.
     */
    @Bean
    public ThreadPoolTaskExecutor accountEmailExecutor() {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(2);
        e.setMaxPoolSize(2);
        e.setQueueCapacity(100);
        e.setThreadNamePrefix("account-email-");
        e.setWaitForTasksToCompleteOnShutdown(true);
        e.setAwaitTerminationSeconds(20);
        return e;
    }
}
