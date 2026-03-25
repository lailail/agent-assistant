package com.example.agentassistant.application.view;

import java.util.List;

public record PlanView(
        String title,
        List<PlanStepView> steps,
        boolean replanned
) {
}
