package com.example.agentassistant.application.service;

import com.example.agentassistant.domain.MemoryItem;
import java.util.List;

public interface LongTermMemoryService {

    MemoryItem saveNote(String sessionId, String category, String content, String source);

    List<MemoryItem> recall(String sessionId, String query);

    List<MemoryItem> findBySession(String sessionId);
}
