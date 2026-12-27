alter table tasks add column reminder_sent_at timestamp(6);

-- Reminders that were due long ago have already been sent (at every restart, in fact).
-- Those due within the last hour are left alone: at worst one is sent twice, but none is lost.
update tasks
set reminder_sent_at = localtimestamp
where completed = false
  and due_date - reminder_minutes_before * interval '1 minute' < localtimestamp - interval '1 hour';
