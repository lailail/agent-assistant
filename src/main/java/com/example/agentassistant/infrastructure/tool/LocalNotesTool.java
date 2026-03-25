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
public class LocalNotesTool implements AgentTool {

    // 本地笔记工具用于演示“工具调用 + 持久化”这类非常直观的 Agent 能力。
    private final JsonFileStore<LocalNote> store;

    public LocalNotesTool(ObjectMapper objectMapper, AgentProperties properties) {
        Path path = Path.of(properties.getStorage().getDataDir(), "notes.json");
        this.store = new JsonFileStore<>(objectMapper, path, new TypeReference<>() {
        });
    }

    @Override
    public String name() {
        return "local_notes";
    }

    @Override
    public String description() {
        return "Reads and writes durable local notes.";
    }

    @Override
    public synchronized ToolExecutionResult execute(ToolExecutionRequest request) {
        String normalized = request.userInput().toLowerCase(Locale.ROOT);
        List<LocalNote> notes = new ArrayList<>(store.readAll());
        if (normalized.contains("save") || normalized.contains("note:") || normalized.contains("记住") || normalized.contains("笔记")) {
            // 命中保存意图时，直接把整段输入落成一条笔记。
            LocalNote note = new LocalNote(UUID.randomUUID().toString(), request.sessionId(), request.userInput(), Instant.now());
            notes.add(note);
            store.writeAll(notes);
            return new ToolExecutionResult(true, "Saved note: " + trim(note.content()), note.content(), Map.of("noteId", note.id()));
        }

        // 否则走查询逻辑：只查当前 session 下的笔记，避免不同用户/会话串数据。
        List<LocalNote> matched = notes.stream()
                .filter(note -> note.sessionId().equals(request.sessionId()))
                .filter(note -> normalized.isBlank() || note.content().toLowerCase(Locale.ROOT).contains(normalized))
                .limit(5)
                .collect(Collectors.toList());
        String summary = matched.isEmpty()
                ? "No matching notes found."
                : matched.stream().map(note -> "- " + trim(note.content())).collect(Collectors.joining("\n"));
        return new ToolExecutionResult(true, summary, summary, Map.of("count", matched.size()));
    }

    private String trim(String content) {
        // 命令行和日志里只展示短摘要，避免笔记内容太长影响可读性。
        return content.length() > 120 ? content.substring(0, 120) + "..." : content;
    }

    public record LocalNote(String id, String sessionId, String content, Instant createdAt) {
    }
}
