package com.example.agentassistant.infrastructure.tool;

import com.example.agentassistant.domain.tool.AgentTool;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import com.example.agentassistant.infrastructure.config.AgentProperties;
import com.example.agentassistant.infrastructure.memory.JsonFileStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TaskStoreTool implements AgentTool {

    // 任务工具用于把自然语言请求转成“后续可跟踪的待办项”。
    private final JsonFileStore<StoredTask> store;

    public TaskStoreTool(ObjectMapper objectMapper, AgentProperties properties) {
        Path path = Path.of(properties.getStorage().getDataDir(), "tasks.json");
        this.store = new JsonFileStore<>(objectMapper, path, new TypeReference<>() {
        });
    }

    @Override
    public String name() {
        return "task_store";
    }

    @Override
    public String description() {
        return "Creates and lists structured personal tasks.";
    }

    @Override
    public synchronized ToolExecutionResult execute(ToolExecutionRequest request) {
        List<StoredTask> tasks = new ArrayList<>(store.readAll());
        String normalized = request.userInput().toLowerCase(Locale.ROOT);
        if (normalized.contains("task") || normalized.contains("todo") || normalized.contains("待办") || normalized.contains("任务")) {
            // 这里用当前步骤目标作为任务标题，比直接保存整段用户输入更聚焦。
            StoredTask task = new StoredTask(UUID.randomUUID().toString(), request.sessionId(), request.stepObjective(), "OPEN", Instant.now());
            tasks.add(task);
            store.writeAll(tasks);
            return new ToolExecutionResult(true, "Created task: " + task.title(), task.title(), Map.of("taskId", task.id()));
        }

        // 没有创建意图时就按“查看当前会话任务列表”处理。
        List<StoredTask> sessionTasks = tasks.stream()
                .filter(task -> task.sessionId().equals(request.sessionId()))
                .limit(10)
                .collect(Collectors.toList());
        String summary = sessionTasks.isEmpty()
                ? "No tasks stored."
                : sessionTasks.stream().map(task -> task.status() + " - " + task.title()).collect(Collectors.joining("\n"));
        return new ToolExecutionResult(true, summary, summary, Map.of("count", sessionTasks.size()));
    }

    public record StoredTask(String id, String sessionId, String title, String status, Instant createdAt) {
    }
}
