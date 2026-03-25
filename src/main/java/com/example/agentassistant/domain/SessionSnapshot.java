package com.example.agentassistant.domain;

import java.time.Instant;
import java.util.List;

public record SessionSnapshot(
        String sessionId,
        List<String> recentMessages,
        List<String> recentTaskIds,
        List<MemoryItem> recalledMemories,
        Instant updatedAt
) {
}
