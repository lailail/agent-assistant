package com.example.agentassistant.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record TaskExecutionResult(
        String taskId,
        String sessionId,
        String status,
        String finalAnswer,
        ExecutionPlan plan,
        List<ToolInvocationRecord> toolInvocations,
        List<MemoryItem> recalledMemories,
        Map<String, PlanStepStatus> stepStatuses,
        Instant createdAt,
        Instant completedAt
) {
}
