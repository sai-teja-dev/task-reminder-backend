package com.mywaysai.automatedtaskremindertrackingapplication;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Before the switch, today's frontend (which has no login) must keep working. */
@TestPropertySource(properties = "alertme.ownership.enforced=false")
class OpenModeTest extends ApiTest {

    @Test
    void worksWithoutLoginAsBefore() throws Exception {
        long id = addTask(null, "Old style", "2099-12-31T12:00");
        send(get("/tasks/list"), null, null).andExpect(jsonPath("$", hasSize(1)));
        send(get("/tasks/" + id), null, null).andExpect(jsonPath("$.reminderMinutesBefore").value(30));
        send(put("/tasks/update"), null, Map.of("id", id, "title", "Edited")).andExpect(status().isOk());
        send(put("/tasks/complete/" + id), null, null).andExpect(status().isOk());
        send(get("/reports/overview"), null, null).andExpect(jsonPath("$.completed").value(1));
        send(delete("/tasks/delete/" + id), null, null).andExpect(status().isNoContent());
        send(get("/tasks/" + id), null, null).andExpect(status().isNotFound());
    }

    @Test
    void tasksOfSignedInUsersAlreadyGetTheirOwner() throws Exception {
        long id = addTask(session("carol@example.com"), "Mine", "2099-12-31T12:00");
        assertThat(db.queryForObject("select u.email from tasks t join users u on u.id = t.user_id where t.id = ?",
                String.class, id)).isEqualTo("carol@example.com");
    }
}
