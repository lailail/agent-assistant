package com.example.agentassistant.infrastructure.memory;

import com.example.agentassistant.application.service.LongTermMemoryService;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.infrastructure.config.AgentProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class FileBackedLongTermMemoryService implements LongTermMemoryService {

    private final JsonFileStore<MemoryItem> store;

    public FileBackedLongTermMemoryService(ObjectMapper objectMapper, AgentProperties properties) {
        Path path = Path.of(properties.getStorage().getDataDir(), "memory.json");
        this.store = new JsonFileStore<>(objectMapper, path, new TypeReference<>() {
        });
    }

    @Override
    public synchronized MemoryItem saveNote(String sessionId, String category, String content, String source) {
        // 用文件做持久化可以让 MVP 保持轻量，同时又能体现“长期记忆可落盘”的能力。
        List<MemoryItem> items = store.readAll();
        MemoryItem item = new MemoryItem(
                UUID.randomUUID().toString(),
                sessionId,
                category,
                content,
                source,
                Instant.now()
        );
        items.add(item);
        store.writeAll(items);
        return item;
    }

    @Override
    public synchronized List<MemoryItem> recall(String sessionId, String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.ROOT);
        // v1 的召回策略刻意保持简单：按 session 过滤、按关键词匹配、按时间倒序返回。
        return store.readAll().stream()
                .filter(item -> sessionId == null || sessionId.isBlank() || sessionId.equals(item.sessionId()))
                .filter(item -> normalized.isBlank()
                        || item.content().toLowerCase(Locale.ROOT).contains(normalized)
                        || item.category().toLowerCase(Locale.ROOT).contains(normalized))
                .sorted(Comparator.comparing(MemoryItem::createdAt).reversed())
                .limit(5)
                .collect(Collectors.toList());
    }

    @Override
    public synchronized List<MemoryItem> findBySession(String sessionId) {
        return store.readAll().stream()
                .filter(item -> sessionId.equals(item.sessionId()))
                .sorted(Comparator.comparing(MemoryItem::createdAt).reversed())
                .collect(Collectors.toList());
    }
}
