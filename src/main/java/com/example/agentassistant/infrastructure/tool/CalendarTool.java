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
public class CalendarTool implements AgentTool {

    // 日程工具目前是简化版实现，核心目的是体现“可操作型工具”而不是日历算法本身。
    private final JsonFileStore<CalendarItem> store;

    public CalendarTool(ObjectMapper objectMapper, AgentProperties properties) {
        Path path = Path.of(properties.getStorage().getDataDir(), "calendar.json");
        this.store = new JsonFileStore<>(objectMapper, path, new TypeReference<>() {
        });
    }

    @Override
    public String name() {
        return "calendar";
    }

    @Override
    public String description() {
        return "Stores and lists schedule items for the assistant.";
    }

    @Override
    public synchronized ToolExecutionResult execute(ToolExecutionRequest request) {
        List<CalendarItem> items = new ArrayList<>(store.readAll());
        String normalized = request.userInput().toLowerCase(Locale.ROOT);
        if (normalized.contains("add") || normalized.contains("schedule") || normalized.contains("安排") || normalized.contains("会议")) {
            // MVP 里先把原始文本存下来，后续如果需要可再升级成结构化时间字段。
            CalendarItem item = new CalendarItem(UUID.randomUUID().toString(), request.sessionId(), request.userInput(), Instant.now());
            items.add(item);
            store.writeAll(items);
            return new ToolExecutionResult(true, "Scheduled item saved: " + request.userInput(), request.userInput(), Map.of("calendarItemId", item.id()));
        }

        // 查询时只返回当前会话内的数据，模拟个人助手的私有日程视角。
        List<CalendarItem> sessionItems = items.stream()
                .filter(item -> item.sessionId().equals(request.sessionId()))
                .limit(10)
                .collect(Collectors.toList());
        String summary = sessionItems.isEmpty()
                ? "No calendar items found for this session."
                : sessionItems.stream().map(CalendarItem::rawText).collect(Collectors.joining("\n"));
        return new ToolExecutionResult(true, summary, summary, Map.of("count", sessionItems.size()));
    }

    public record CalendarItem(String id, String sessionId, String rawText, Instant createdAt) {
    }
}
