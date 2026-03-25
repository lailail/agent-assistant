package com.example.agentassistant.domain;

public record UserRequest(
        String sessionId,
        String input,
        boolean enablePlanning,
        boolean enableMemory
) {
}
