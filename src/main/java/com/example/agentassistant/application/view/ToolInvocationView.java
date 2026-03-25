package com.example.agentassistant.application.view;

import java.time.Instant;
import java.util.Map;

public record ToolInvocationView(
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
