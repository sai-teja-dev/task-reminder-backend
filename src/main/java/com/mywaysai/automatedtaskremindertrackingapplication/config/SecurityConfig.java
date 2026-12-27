package com.mywaysai.automatedtaskremindertrackingapplication.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import com.mywaysai.automatedtaskremindertrackingapplication.security.SessionAuthenticationFilter;
import com.mywaysai.automatedtaskremindertrackingapplication.security.SessionCookie;
import com.mywaysai.automatedtaskremindertrackingapplication.service.SessionService;

import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionService sessions, SessionCookie cookie,
            @Value("${alertme.ownership.enforced}") boolean ownershipEnforced) throws Exception {
        http
            // Uses the CorsFilter from CorsConfig, which also rejects requests sent by unknown websites.
            // Together with the SameSite=Lax cookie, that is the protection against forged requests,
            // so Spring's CSRF tokens are not needed.
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(new SessionAuthenticationFilter(sessions, cookie), AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(a -> {
                a.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                a.requestMatchers(HttpMethod.POST, "/auth/register", "/auth/login", "/auth/logout",
                        "/auth/forgot-password", "/auth/reset-password").permitAll();
                a.requestMatchers("/health").permitAll();
                // Disabled by default (SWAGGER_ENABLED); these paths then return 404.
                a.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                if (!ownershipEnforced) {
                    a.requestMatchers("/tasks/**", "/schedule/**", "/reports/**").permitAll();
                }
                a.anyRequest().authenticated();
            });
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Argon2id with 19 MiB and 2 iterations, the minimum OWASP recommends.
        return new DelegatingPasswordEncoder("argon2id",
                Map.of("argon2id", new Argon2PasswordEncoder(16, 32, 1, 19456, 2)));
    }
}
