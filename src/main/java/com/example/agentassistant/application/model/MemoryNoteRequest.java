package com.example.agentassistant.application.model;

import jakarta.validation.constraints.NotBlank;

public record MemoryNoteRequest(
        @NotBlank String sessionId,
        @NotBlank String category,
        @NotBlank String content,
        String source
) {
}
