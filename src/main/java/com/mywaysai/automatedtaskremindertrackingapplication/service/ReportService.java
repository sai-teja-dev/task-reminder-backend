package com.mywaysai.automatedtaskremindertrackingapplication.service;

import org.springframework.stereotype.Service;

import com.mywaysai.automatedtaskremindertrackingapplication.entity.Task;
import com.mywaysai.automatedtaskremindertrackingapplication.util.CsvUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {
    private final TaskAccess access;
    public ReportService(TaskAccess access) { this.access = access; }

    public Map<String, Object> overview(UUID userId) {
        List<Task> all = access.all(userId);
        long total = all.size();
        long completed = all.stream().filter(Task::isCompleted).count();
        long pending = total - completed;
        Map<String,Object> m = new HashMap<>();
        m.put("total", total);
        m.put("completed", completed);
        m.put("pending", pending);
        return m;
    }

    public String exportTasksCsv(UUID userId) throws Exception {
        return CsvUtil.tasksToCsv(access.all(userId));
    }
}
