package com.example.agentassistant.domain;

import java.util.List;

public record ExecutionPlan(
        String title,
        List<PlanStep> steps,
        boolean replanned
) {
}
