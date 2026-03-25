package com.example.agentassistant.domain;

import java.time.Instant;
import java.util.Map;

public record ToolInvocationRecord(
        String stepId,
        String toolName,
        String status,
        String inputSummary,
        String outputSummary,
        String errorMessage,
        long durationMs,
        Instant timestamp,
        Map<String, Object> payload
) {
}
