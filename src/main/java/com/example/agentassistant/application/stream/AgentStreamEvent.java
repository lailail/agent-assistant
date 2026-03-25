package com.example.agentassistant.application.stream;

import java.time.Instant;

public record AgentStreamEvent(
        AgentStreamEventType type,
        Instant timestamp,
        Object data
) {
}
