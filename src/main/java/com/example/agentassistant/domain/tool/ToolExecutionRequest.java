package com.example.agentassistant.domain.tool;

public record ToolExecutionRequest(
        String sessionId,
        String taskId,
        String stepId,
        String userInput,
        String stepObjective
) {
}
