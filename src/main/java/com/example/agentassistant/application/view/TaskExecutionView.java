package com.example.agentassistant.application.view;

import java.time.Instant;
import java.util.List;

public record TaskExecutionView(
        String taskId,
        String sessionId,
        String status,
        String finalAnswer,
        PlanView plan,
        List<ToolInvocationView> toolInvocations,
        List<MemoryRecallView> recalledMemories,
        Instant createdAt,
        Instant completedAt
) {
}
