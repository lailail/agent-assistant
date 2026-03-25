package com.example.agentassistant.domain.tool;

import java.util.Map;

public record ToolExecutionResult(
        boolean success,
        String summary,
        String rawOutput,
        Map<String, Object> payload
) {
}
