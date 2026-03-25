package com.example.agentassistant.application.service;

import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.SessionSnapshot;
import java.util.List;

public interface SessionMemoryService {

    SessionSnapshot getOrCreate(String sessionId);

    void appendMessage(String sessionId, String message);

    void appendTask(String sessionId, String taskId);

    void setRecalledMemories(String sessionId, List<MemoryItem> memories);

    SessionSnapshot snapshot(String sessionId);
}
