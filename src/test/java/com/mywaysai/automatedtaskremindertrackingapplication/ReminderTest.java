package com.mywaysai.automatedtaskremindertrackingapplication;

import com.mywaysai.automatedtaskremindertrackingapplication.service.SchedulerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReminderTest extends ApiTest {
    @Autowired SchedulerService scheduler;

    void expectReminders(int count) {
        verify(emails, after(700).times(count)).sendSimpleMail(eq("me@example.com"), startsWith("Reminder: "), any());
    }

    void awaitSent(long id) {
        await().until(() -> db.queryForObject("select reminder_sent_at is not null from tasks where id = ?", Boolean.class, id));
    }

    @Test
    void overdueReminderIsSentOnceEvenAfterRestarts() throws Exception {
        long id = addTask(null, "Overdue", "2020-01-01T12:00");
        awaitSent(id);
        scheduler.init(); // what a restart does
        scheduler.init();
        expectReminders(1);
    }

    @Test
    void aReminderMissedWhileTheServerWasDownIsSentAtStartup() {
        db.update("insert into tasks (title, due_date, completed, reminder_email, reminder_minutes_before) values ('Missed', now() - interval '5 minutes', false, 'me@example.com', 1)");
        scheduler.init();
        expectReminders(1);
    }

    @Test
    void aReminderInTheFutureIsSentAtItsTime() throws Exception {
        String due = java.time.LocalDateTime.now().plusMinutes(30).plusSeconds(2).toString();
        long id = addTask(null, "Soon", due);
        verify(emails, after(700).never()).sendSimpleMail(any(), any(), any()); // nothing is sent on creation
        awaitSent(id);
        expectReminders(1);
    }

    @Test
    void aFailedReminderIsTriedAgainAtTheNextStart() throws Exception {
        when(emails.sendSimpleMail(any(), any(), any())).thenReturn(false);
        addTask(null, "Fails", "2020-01-01T12:00");
        expectReminders(1);
        scheduler.init();
        expectReminders(2);
    }

    @Test
    void reschedulingSendsAgainButEditingTheTitleDoesNot() throws Exception {
        long id = addTask(null, "Edit me", "2020-01-01T12:00");
        awaitSent(id);
        Map<String, Object> task = new HashMap<>(json.readValue(
                send(get("/tasks/" + id), null, null).andReturn().getResponse().getContentAsString(), Map.class));
        task.put("title", "New title");
        send(put("/tasks/update"), null, task).andExpect(status().isOk());
        expectReminders(1);
        task.put("dueDate", "2020-01-02T12:00:00");
        send(put("/tasks/update"), null, task).andExpect(status().isOk());
        expectReminders(2);
        awaitSent(id);
        send(post("/schedule/set/" + id), null, null).andExpect(status().isOk());
        expectReminders(3);
    }

    @Test
    void completedAndDeletedTasksAreNotReminded() throws Exception {
        String due = java.time.LocalDateTime.now().plusMinutes(30).plusSeconds(1).toString();
        send(put("/tasks/complete/" + addTask(null, "Done", due)), null, null).andExpect(status().isOk());
        send(delete("/tasks/delete/" + addTask(null, "Gone", due)), null, null).andExpect(status().isNoContent());
        verify(emails, after(2000).never()).sendSimpleMail(any(), startsWith("Reminder: "), any());
        assertThat(db.queryForObject("select count(*) from tasks", Integer.class)).isEqualTo(1);
    }
}
