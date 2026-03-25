package com.example.agentassistant.infrastructure.memory;

import com.example.agentassistant.application.service.TaskStoreService;
import com.example.agentassistant.domain.TaskExecutionResult;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class InMemoryTaskStoreService implements TaskStoreService {

    // MVP 先用内存存储任务执行结果，方便快速演示历史查看能力。
    private final Map<String, TaskExecutionResult> tasks = new ConcurrentHashMap<>();

    @Override
    public void save(TaskExecutionResult result) {
        tasks.put(result.taskId(), result);
    }

    @Override
    public TaskExecutionResult findById(String taskId) {
        return tasks.get(taskId);
    }

    @Override
    public List<TaskExecutionResult> findBySession(String sessionId) {
        return tasks.values().stream()
                .filter(task -> task.sessionId().equals(sessionId))
                .sorted(Comparator.comparing(TaskExecutionResult::createdAt, Comparator.nullsLast(Comparator.<Instant>naturalOrder())).reversed())
                .limit(20)
                .toList();
    }
}
