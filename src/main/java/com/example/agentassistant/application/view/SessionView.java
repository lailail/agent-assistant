package com.example.agentassistant.application.view;

import java.time.Instant;
import java.util.List;

public record SessionView(
        String sessionId,
        List<String> recentMessages,
        List<String> recentTaskIds,
        List<TaskExecutionView> recentTasks,
        List<MemoryRecallView> recalledMemories,
        Instant updatedAt
) {
}
