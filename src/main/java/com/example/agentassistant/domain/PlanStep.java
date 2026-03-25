package com.example.agentassistant.domain;

public record PlanStep(
        String id,
        String objective,
        String toolName,
        String rationale
) {
}
