package com.example.agentassistant.application.service;

import com.example.agentassistant.application.model.ExecuteAgentRequest;
import com.example.agentassistant.application.stream.AgentExecutionListener;
import com.example.agentassistant.application.stream.AgentStreamEvent;
import com.example.agentassistant.application.stream.AgentStreamEventType;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.domain.PlanStepStatus;
import com.example.agentassistant.domain.TaskExecutionResult;
import com.example.agentassistant.domain.ToolInvocationRecord;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import com.example.agentassistant.infrastructure.llm.LlmGateway;
import com.example.agentassistant.infrastructure.tool.ToolRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgentOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(AgentOrchestratorService.class);

    private final PlanningService planningService;
    private final ToolRegistry toolRegistry;
    private final SessionMemoryService sessionMemoryService;
    private final LongTermMemoryService longTermMemoryService;
    private final TaskStoreService taskStoreService;
    private final LlmGateway llmGateway;
    private final AgentViewMapper viewMapper;

    public AgentOrchestratorService(
            PlanningService planningService,
            ToolRegistry toolRegistry,
            SessionMemoryService sessionMemoryService,
            LongTermMemoryService longTermMemoryService,
            TaskStoreService taskStoreService,
            LlmGateway llmGateway,
            AgentViewMapper viewMapper
    ) {
        this.planningService = planningService;
        this.toolRegistry = toolRegistry;
        this.sessionMemoryService = sessionMemoryService;
        this.longTermMemoryService = longTermMemoryService;
        this.taskStoreService = taskStoreService;
        this.llmGateway = llmGateway;
        this.viewMapper = viewMapper;
    }

    public TaskExecutionResult execute(ExecuteAgentRequest request) {
        return executeInternal(request, AgentExecutionListener.noop());
    }

    public TaskExecutionResult executeStreaming(ExecuteAgentRequest request, AgentExecutionListener listener) {
        return executeInternal(request, listener);
    }

    private TaskExecutionResult executeInternal(ExecuteAgentRequest request, AgentExecutionListener listener) {
        String sessionId = request.sessionId() == null || request.sessionId().isBlank()
                ? "session-" + UUID.randomUUID().toString().substring(0, 8)
                : request.sessionId();
        String taskId = "task-" + UUID.randomUUID().toString().substring(0, 8);
        boolean enablePlanning = request.enablePlanning() == null || request.enablePlanning();
        boolean enableMemory = request.enableMemory() == null || request.enableMemory();
        Instant createdAt = Instant.now();

        emit(listener, AgentStreamEventType.TASK_STARTED, Map.of(
                "taskId", taskId,
                "sessionId", sessionId,
                "input", request.input()
        ));

        sessionMemoryService.getOrCreate(sessionId);
        sessionMemoryService.appendMessage(sessionId, "USER: " + request.input());

        List<MemoryItem> recalledMemories = enableMemory ? longTermMemoryService.recall(sessionId, request.input()) : List.of();
        sessionMemoryService.setRecalledMemories(sessionId, recalledMemories);
        emit(listener, AgentStreamEventType.MEMORY_RECALLED, recalledMemories.stream().map(viewMapper::toMemoryRecallView).toList());

        ExecutionPlan plan = planningService.createPlan(request.input(), enablePlanning, recalledMemories);
        Map<String, PlanStepStatus> stepStatuses = initializeStepStatuses(plan);
        emit(listener, AgentStreamEventType.PLAN_CREATED, viewMapper.toPlanView(plan, stepStatuses));

        List<ToolInvocationRecord> records = executePlan(sessionId, taskId, request.input(), plan, stepStatuses, listener);

        String finalAnswer = llmGateway.summarize(request.input(), plan, records, recalledMemories);
        emit(listener, AgentStreamEventType.FINAL_ANSWER, Map.of("taskId", taskId, "finalAnswer", finalAnswer));

        maybePersistMemory(sessionId, request.input(), finalAnswer, enableMemory);

        TaskExecutionResult result = new TaskExecutionResult(
                taskId,
                sessionId,
                "COMPLETED",
                finalAnswer,
                plan,
                records,
                recalledMemories,
                stepStatuses,
                createdAt,
                Instant.now()
        );
        taskStoreService.save(result);
        sessionMemoryService.appendTask(sessionId, taskId);
        sessionMemoryService.appendMessage(sessionId, "ASSISTANT: " + finalAnswer);

        emit(listener, AgentStreamEventType.TASK_COMPLETED, viewMapper.toTaskExecutionView(result));
        return result;
    }

    private List<ToolInvocationRecord> executePlan(
            String sessionId,
            String taskId,
            String input,
            ExecutionPlan plan,
            Map<String, PlanStepStatus> stepStatuses,
            AgentExecutionListener listener
    ) {
        List<ToolInvocationRecord> records = new ArrayList<>();
        List<PlanStep> completedSteps = new ArrayList<>();

        for (PlanStep step : plan.steps()) {
            stepStatuses.put(step.id(), PlanStepStatus.RUNNING);
            emit(listener, AgentStreamEventType.STEP_STARTED, viewMapper.toPlanStepView(step, PlanStepStatus.RUNNING));

            if ("none".equalsIgnoreCase(step.toolName())) {
                ToolInvocationRecord record = new ToolInvocationRecord(
                        step.id(),
                        "none",
                        "SKIPPED",
                        step.objective(),
                        "Reasoning-only step",
                        null,
                        0,
                        Instant.now(),
                        Map.of("rationale", step.rationale())
                );
                stepStatuses.put(step.id(), PlanStepStatus.SKIPPED);
                records.add(record);
                completedSteps.add(step);
                emit(listener, AgentStreamEventType.STEP_UPDATED, viewMapper.toPlanStepView(step, PlanStepStatus.SKIPPED));
                continue;
            }

            long start = System.currentTimeMillis();
            ToolExecutionResult toolResult = toolRegistry.find(step.toolName())
                    .map(tool -> tool.execute(new ToolExecutionRequest(sessionId, taskId, step.id(), input, step.objective())))
                    .orElseGet(() -> new ToolExecutionResult(false, "Tool not found", "", Map.of("toolName", step.toolName())));

            ToolInvocationRecord record = new ToolInvocationRecord(
                    step.id(),
                    step.toolName(),
                    toolResult.success() ? "SUCCESS" : "FAILED",
                    step.objective(),
                    toolResult.summary(),
                    toolResult.success() ? null : toolResult.rawOutput(),
                    System.currentTimeMillis() - start,
                    Instant.now(),
                    toolResult.payload()
            );
            log.info("Executed tool {} for step {} with status {}", step.toolName(), step.id(), record.status());
            records.add(record);

            if (toolResult.success()) {
                stepStatuses.put(step.id(), PlanStepStatus.COMPLETED);
                completedSteps.add(step);
                emit(listener, AgentStreamEventType.TOOL_SUCCEEDED, viewMapper.toToolInvocationView(record));
                emit(listener, AgentStreamEventType.STEP_UPDATED, viewMapper.toPlanStepView(step, PlanStepStatus.COMPLETED));
                continue;
            }

            stepStatuses.put(step.id(), PlanStepStatus.FAILED);
            emit(listener, AgentStreamEventType.TOOL_FAILED, viewMapper.toToolInvocationView(record));
            emit(listener, AgentStreamEventType.STEP_UPDATED, viewMapper.toPlanStepView(step, PlanStepStatus.FAILED));

            ExecutionPlan replanned = planningService.replan(input, step, completedSteps);
            if (!replanned.steps().isEmpty()) {
                Map<String, PlanStepStatus> replannedStatuses = initializeStepStatuses(replanned);
                emit(listener, AgentStreamEventType.REPLANNED, viewMapper.toPlanView(replanned, replannedStatuses));
            }
            break;
        }

        return records;
    }

    private void maybePersistMemory(String sessionId, String input, String finalAnswer, boolean enableMemory) {
        if (!enableMemory) {
            return;
        }

        String normalized = input.toLowerCase();
        if (containsAny(normalized, "prefer", "always use", "喜欢", "偏好", "记住")) {
            longTermMemoryService.saveNote(sessionId, "preference", input, "manual-preference");
        }
        if (containsAny(normalized, "career", "resume", "简历", "项目", "目标")) {
            longTermMemoryService.saveNote(sessionId, "profile", finalAnswer, "agent-summary");
        }
    }

    private boolean containsAny(String input, String... candidates) {
        for (String candidate : candidates) {
            if (input.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, PlanStepStatus> initializeStepStatuses(ExecutionPlan plan) {
        Map<String, PlanStepStatus> statuses = new LinkedHashMap<>();
        for (PlanStep step : plan.steps()) {
            statuses.put(step.id(), PlanStepStatus.PENDING);
        }
        return statuses;
    }

    private void emit(AgentExecutionListener listener, AgentStreamEventType type, Object data) {
        listener.onEvent(new AgentStreamEvent(type, Instant.now(), data));
    }
}
