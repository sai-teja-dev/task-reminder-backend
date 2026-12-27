package com.mywaysai.automatedtaskremindertrackingapplication;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = "alertme.ownership.enforced=true")
class TaskOwnershipTest extends ApiTest {
    Cookie alice, bob;
    long aliceTask;

    @BeforeEach
    void twoUsers() throws Exception {
        alice = session("alice@example.com");
        bob = session("bob@example.com");
        aliceTask = addTask(alice, "Meeting", "2099-12-31T12:00");
    }

    Map<String, Object> row() { return db.queryForMap("select * from tasks where id = ?", aliceTask); }

    @Test
    void ownerCanUseEveryEndpoint() throws Exception {
        send(get("/tasks/list"), alice, null).andExpect(jsonPath("$", hasSize(1)));
        send(get("/tasks/" + aliceTask), alice, null).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Meeting"))
                .andExpect(jsonPath("$.length()").value(9)).andExpect(jsonPath("$.user").doesNotExist());
        send(put("/tasks/update"), alice, Map.of("id", aliceTask, "title", "Moved", "dueDate", "2099-12-30T12:00:00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Moved"));
        send(post("/schedule/set/" + aliceTask), alice, null).andExpect(status().isOk());
        send(get("/schedule/reminders/" + aliceTask), alice, null).andExpect(status().isOk());
        send(put("/tasks/complete/" + aliceTask), alice, null).andExpect(jsonPath("$.completed").value(true));
        send(get("/reports/overview"), alice, null).andExpect(jsonPath("$.completed").value(1));
        send(post("/reports/export"), alice, null).andExpect(content().string(containsString("Moved")));
        send(delete("/tasks/delete/" + aliceTask), alice, null).andExpect(status().isNoContent());
        send(get("/tasks/list"), alice, null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void healthIsPublicAndTasksAreNot() throws Exception {
        send(get("/health"), null, null).andExpect(status().isOk()).andExpect(content().string("ok"));
        send(head("/health"), null, null).andExpect(status().isOk());
        send(get("/tasks/list"), null, null).andExpect(status().isUnauthorized());
    }

    List<Supplier<MockHttpServletRequestBuilder>> requestsForAliceTask() {
        return List.of(
                () -> get("/tasks/" + aliceTask),
                () -> put("/tasks/update").contentType("application/json").content("{\"id\":" + aliceTask + ",\"title\":\"hacked\"}"),
                () -> put("/tasks/complete/" + aliceTask),
                () -> delete("/tasks/delete/" + aliceTask),
                () -> post("/schedule/set/" + aliceTask),
                () -> get("/schedule/reminders/" + aliceTask));
    }

    @Test
    void anotherUserGetsNotFoundAndChangesNothing() throws Exception {
        Map<String, Object> before = row();
        for (var request : requestsForAliceTask()) send(request.get(), bob, null).andExpect(status().isNotFound());
        assertThat(row()).isEqualTo(before);
    }

    @Test
    void anotherUsersListOverviewAndExportAreEmpty() throws Exception {
        send(get("/tasks/list"), bob, null).andExpect(jsonPath("$", hasSize(0)));
        send(get("/reports/overview"), bob, null).andExpect(jsonPath("$.total").value(0));
        send(post("/reports/export"), bob, null).andExpect(content().string(not(containsString("Meeting"))));
    }

    @Test
    void signedOutVisitorIsRefusedEverywhere() throws Exception {
        Map<String, Object> before = row();
        for (var request : requestsForAliceTask()) send(request.get(), null, null).andExpect(status().isUnauthorized());
        send(get("/tasks/list"), null, null).andExpect(status().isUnauthorized());
        send(post("/tasks/add"), null, Map.of("title", "x")).andExpect(status().isUnauthorized());
        send(get("/reports/overview"), null, null).andExpect(status().isUnauthorized());
        send(post("/reports/export"), null, null).andExpect(status().isUnauthorized());
        send(get("/tasks/list"), new Cookie(COOKIE, "made-up"), null).andExpect(status().isUnauthorized());
        assertThat(row()).isEqualTo(before);
    }

    @Test
    void ownerCannotBeChosenInTheRequest() throws Exception {
        Object aliceId = row().get("user_id");
        send(post("/tasks/add"), bob, Map.of("title", "Planted", "user", Map.of("id", aliceId), "userId", aliceId, "user_id", aliceId));
        send(get("/tasks/list"), alice, null).andExpect(jsonPath("$", hasSize(1)));
        send(get("/tasks/list"), bob, null).andExpect(jsonPath("$[0].title").value("Planted"));
    }

    @Test
    void requestsFromUnknownWebsitesAreRefused() throws Exception {
        send(put("/tasks/complete/" + aliceTask).header("Origin", "https://evil.example"), alice, null).andExpect(status().isForbidden());
        send(put("/tasks/complete/" + aliceTask).header("Origin", "https://alertme.online"), alice, null).andExpect(status().isOk());
    }

    @Test
    void privateResponsesAreNotCached() throws Exception {
        send(get("/tasks/list"), alice, null).andExpect(header().string("Cache-Control", containsString("no-store")));
    }
}
