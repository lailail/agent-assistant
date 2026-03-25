package com.example.agentassistant.application.service;

import com.example.agentassistant.domain.TaskExecutionResult;
import java.util.List;

public interface TaskStoreService {

    void save(TaskExecutionResult result);

    TaskExecutionResult findById(String taskId);

    List<TaskExecutionResult> findBySession(String sessionId);
}
