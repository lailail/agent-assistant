package com.example.agentassistant.domain;

import java.time.Instant;

public record MemoryItem(
        String id,
        String sessionId,
        String category,
        String content,
        String source,
        Instant createdAt
) {
}
