package com.example.agentassistant.infrastructure.memory;

import com.example.agentassistant.application.service.SessionMemoryService;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.SessionSnapshot;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class InMemorySessionMemoryService implements SessionMemoryService {

    // 这里限制短期记忆长度，防止会话上下文无限增长。
    private static final int MAX_MESSAGES = 12;
    private static final int MAX_TASKS = 10;

    // key 是 sessionId，value 是该会话对应的短期上下文状态。
    private final Map<String, SessionState> sessions = new ConcurrentHashMap<>();

    @Override
    public SessionSnapshot getOrCreate(String sessionId) {
        // 对外暴露成“获取或创建”，内部直接复用 snapshot 逻辑即可。
        return snapshot(sessionId);
    }

    @Override
    public void appendMessage(String sessionId, String message) {
        // computeIfAbsent 的作用是：如果 session 不存在，就先初始化再写入。
        SessionState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionState());
        push(state.messages, message, MAX_MESSAGES);
        state.updatedAt = Instant.now();
    }

    @Override
    public void appendTask(String sessionId, String taskId) {
        SessionState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionState());
        push(state.taskIds, taskId, MAX_TASKS);
        state.updatedAt = Instant.now();
    }

    @Override
    public void setRecalledMemories(String sessionId, List<MemoryItem> memories) {
        // 这里保存的是“本次执行命中了哪些长期记忆”，方便后续调试和展示。
        SessionState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionState());
        state.recalledMemories = new ArrayList<>(memories);
        state.updatedAt = Instant.now();
    }

    @Override
    public SessionSnapshot snapshot(String sessionId) {
        // 返回副本而不是可变集合，避免调用方误修改内部状态。
        SessionState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionState());
        return new SessionSnapshot(
                sessionId,
                List.copyOf(state.messages),
                List.copyOf(state.taskIds),
                List.copyOf(state.recalledMemories),
                state.updatedAt
        );
    }

    private void push(Deque<String> deque, String value, int maxSize) {
        if (deque.size() == maxSize) {
            // 超出容量时移除最早的数据，保留最近上下文。
            deque.removeFirst();
        }
        deque.addLast(value);
    }

    private static class SessionState {
        // 用双端队列是因为“头删尾加”都很方便，适合维护固定窗口大小的历史记录。
        private final Deque<String> messages = new ArrayDeque<>();
        private final Deque<String> taskIds = new ArrayDeque<>();
        private List<MemoryItem> recalledMemories = new ArrayList<>();
        private Instant updatedAt = Instant.now();
    }
}
