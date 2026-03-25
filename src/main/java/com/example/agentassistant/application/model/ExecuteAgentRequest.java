package com.example.agentassistant.application.model;

import jakarta.validation.constraints.NotBlank;

public record ExecuteAgentRequest(
        String sessionId,
        @NotBlank String input,
        Boolean enablePlanning,
        Boolean enableMemory
) {
}
