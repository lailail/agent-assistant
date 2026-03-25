package com.example.agentassistant.application.view;

import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.domain.PlanStepStatus;
import com.example.agentassistant.domain.SessionSnapshot;
import com.example.agentassistant.domain.TaskExecutionResult;
import com.example.agentassistant.domain.ToolInvocationRecord;
import com.example.agentassistant.domain.tool.AgentTool;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AgentViewMapper {

    public TaskExecutionView toTaskExecutionView(TaskExecutionResult result) {
        return new TaskExecutionView(
                result.taskId(),
                result.sessionId(),
                result.status(),
                result.finalAnswer(),
                toPlanView(result.plan(), result.stepStatuses()),
                result.toolInvocations().stream().map(this::toToolInvocationView).toList(),
                result.recalledMemories().stream().map(this::toMemoryRecallView).toList(),
                result.createdAt(),
                result.completedAt()
        );
    }

    public PlanView toPlanView(ExecutionPlan plan, Map<String, PlanStepStatus> stepStatuses) {
        List<PlanStepView> steps = plan.steps().stream()
                .map(step -> toPlanStepView(step, stepStatuses.getOrDefault(step.id(), PlanStepStatus.PENDING)))
                .toList();
        return new PlanView(plan.title(), steps, plan.replanned());
    }

    public PlanStepView toPlanStepView(PlanStep step, PlanStepStatus status) {
        return new PlanStepView(step.id(), step.objective(), step.toolName(), step.rationale(), status.name());
    }

    public ToolInvocationView toToolInvocationView(ToolInvocationRecord record) {
        return new ToolInvocationView(
                record.stepId(),
                record.toolName(),
                record.status(),
                record.inputSummary(),
                record.outputSummary(),
                record.errorMessage(),
                record.durationMs(),
                record.timestamp(),
                record.payload()
        );
    }

    public MemoryRecallView toMemoryRecallView(MemoryItem item) {
        boolean manual = item.source() != null && item.source().startsWith("manual");
        return new MemoryRecallView(item.id(), item.category(), item.content(), item.source(), item.createdAt(), manual);
    }

    public SessionView toSessionView(SessionSnapshot snapshot, List<TaskExecutionResult> recentTasks) {
        return new SessionView(
                snapshot.sessionId(),
                snapshot.recentMessages(),
                snapshot.recentTaskIds(),
                recentTasks.stream().map(this::toTaskExecutionView).toList(),
                snapshot.recalledMemories().stream().map(this::toMemoryRecallView).toList(),
                snapshot.updatedAt()
        );
    }

    public AgentToolView toAgentToolView(AgentTool tool) {
        return new AgentToolView(tool.name(), tool.description());
    }
}
