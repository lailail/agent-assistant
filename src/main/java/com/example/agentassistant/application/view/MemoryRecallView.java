package com.example.agentassistant.application.view;

import java.time.Instant;

public record MemoryRecallView(
        String id,
        String category,
        String content,
        String source,
        Instant createdAt,
        boolean manual
) {
}
