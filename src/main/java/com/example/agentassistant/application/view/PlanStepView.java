package com.example.agentassistant.application.view;

public record PlanStepView(
        String id,
        String objective,
        String toolName,
        String rationale,
        String status
) {
}
