package com.mywaysai.automatedtaskremindertrackingapplication;

import com.mywaysai.automatedtaskremindertrackingapplication.repository.*;
import com.mywaysai.automatedtaskremindertrackingapplication.service.EmailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the whole application against a real database; only the sending of email is replaced. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTest {
    static final String COOKIE = "__Host-alertme_session";
    static final String PASSWORD = "correct horse battery";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @MockitoBean EmailService emails;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        String url = TestDatabase.create();
        r.add("spring.datasource.url", () -> url);
        r.add("spring.datasource.username", () -> "postgres");
        r.add("spring.datasource.password", () -> "");
        r.add("spring.datasource.hikari.maximum-pool-size", () -> 5);
    }

    @BeforeEach
    void emailsAreAccepted() { when(emails.sendSimpleMail(any(), any(), any())).thenReturn(true); }

    @AfterEach
    void cleanUp() {
        db.execute("delete from tasks");
        db.execute("delete from users where account_type = 'USER'");
    }

    ResultActions send(MockHttpServletRequestBuilder request, Cookie session, Object body) throws Exception {
        if (session != null) request.cookie(session);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }

    void register(String email) throws Exception {
        send(post("/auth/register"), null, Map.of("email", email, "password", PASSWORD)).andExpect(status().isCreated());
    }

    ResultActions login(String email, String password) throws Exception {
        return send(post("/auth/login"), null, Map.of("email", email, "password", password));
    }

    Cookie session(String email) throws Exception {
        register(email);
        return login(email, PASSWORD).andExpect(status().isNoContent()).andReturn().getResponse().getCookie(COOKIE);
    }

    long addTask(Cookie session, String title, String dueDate) throws Exception {
        JsonNode task = json.readTree(send(post("/tasks/add"), session, Map.of("title", title, "description", "secret text",
                "dueDate", dueDate, "reminderEmail", "me@example.com", "reminderMinutesBefore", "30"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return task.get("id").asLong();
    }
}
