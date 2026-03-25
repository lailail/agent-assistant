package com.example.agentassistant.application;

import com.example.agentassistant.application.model.ExecuteAgentRequest;
import com.example.agentassistant.application.service.AgentOrchestratorService;
import com.example.agentassistant.application.service.LongTermMemoryService;
import com.example.agentassistant.application.service.PlanningService;
import com.example.agentassistant.application.stream.AgentStreamEvent;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.domain.PlanStepStatus;
import com.example.agentassistant.domain.TaskExecutionResult;
import com.example.agentassistant.domain.ToolInvocationRecord;
import com.example.agentassistant.domain.tool.AgentTool;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import com.example.agentassistant.infrastructure.llm.LlmGateway;
import com.example.agentassistant.infrastructure.memory.InMemorySessionMemoryService;
import com.example.agentassistant.infrastructure.memory.InMemoryTaskStoreService;
import com.example.agentassistant.infrastructure.tool.ToolRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgentOrchestratorServiceTest {

    @Test
    void shouldExecutePlanAndPersistTaskResult() {
        StubLlmGateway llmGateway = new StubLlmGateway();
        PlanningService planningService = new PlanningService(llmGateway);
        AgentOrchestratorService service = new AgentOrchestratorService(
                planningService,
                new ToolRegistry(List.of(new StubTool())),
                new InMemorySessionMemoryService(),
                new StubMemoryService(),
                new InMemoryTaskStoreService(),
                llmGateway,
                new AgentViewMapper()
        );

        TaskExecutionResult result = service.execute(new ExecuteAgentRequest("test-session", "帮我处理任务", true, true));

        assertThat(result.taskId()).isNotBlank();
        assertThat(result.toolInvocations()).extracting(ToolInvocationRecord::toolName).contains("web_search");
        assertThat(result.stepStatuses()).containsEntry("step-1", PlanStepStatus.COMPLETED);
        assertThat(result.finalAnswer()).contains("stub summary");
    }

    @Test
    void shouldEmitStreamingEvents() {
        StubLlmGateway llmGateway = new StubLlmGateway();
        PlanningService planningService = new PlanningService(llmGateway);
        AgentOrchestratorService service = new AgentOrchestratorService(
                planningService,
                new ToolRegistry(List.of(new StubTool())),
                new InMemorySessionMemoryService(),
                new StubMemoryService(),
                new InMemoryTaskStoreService(),
                llmGateway,
                new AgentViewMapper()
        );
        List<AgentStreamEvent> events = new ArrayList<>();

        service.executeStreaming(
                new ExecuteAgentRequest("stream-session", "帮我搜索资料并总结", true, true),
                events::add
        );

        assertThat(events).extracting(event -> event.type().name())
                .contains("TASK_STARTED", "MEMORY_RECALLED", "PLAN_CREATED", "TOOL_SUCCEEDED", "FINAL_ANSWER", "TASK_COMPLETED");
    }

    private static class StubTool implements AgentTool {
        @Override
        public String name() {
            return "web_search";
        }

        @Override
        public String description() {
            return "stub";
        }

        @Override
        public ToolExecutionResult execute(ToolExecutionRequest request) {
            return new ToolExecutionResult(true, "tool executed", "ok", Map.of("source", "stub"));
        }
    }

    private static class StubLlmGateway implements LlmGateway {
        @Override
        public Optional<ExecutionPlan> plan(String input, List<MemoryItem> memories) {
            return Optional.of(new ExecutionPlan("stub plan", List.of(
                    new PlanStep("step-1", "Search for data", "web_search", "Need supporting information"),
                    new PlanStep("step-2", "Summarize", "none", "Finalize response")
            ), false));
        }

        @Override
        public Optional<ExecutionPlan> replan(String input, PlanStep failedStep, List<PlanStep> completedSteps) {
            return Optional.empty();
        }

        @Override
        public String summarize(String input, ExecutionPlan plan, List<ToolInvocationRecord> records, List<MemoryItem> memories) {
            return "stub summary";
        }
    }

    private static class StubMemoryService implements LongTermMemoryService {
        @Override
        public MemoryItem saveNote(String sessionId, String category, String content, String source) {
            return new MemoryItem("memory-1", sessionId, category, content, source, Instant.now());
        }

        @Override
        public List<MemoryItem> recall(String sessionId, String query) {
            return List.of(new MemoryItem("memory-1", sessionId, "preference", "Prefers Java", "test", Instant.now()));
        }

        @Override
        public List<MemoryItem> findBySession(String sessionId) {
            return List.of();
        }
    }
}
