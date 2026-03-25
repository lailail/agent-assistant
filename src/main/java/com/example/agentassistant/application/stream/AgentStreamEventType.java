package com.example.agentassistant.application.stream;

public enum AgentStreamEventType {
    TASK_STARTED,
    MEMORY_RECALLED,
    PLAN_CREATED,
    STEP_STARTED,
    STEP_UPDATED,
    TOOL_SUCCEEDED,
    TOOL_FAILED,
    REPLANNED,
    FINAL_ANSWER,
    TASK_COMPLETED
}
