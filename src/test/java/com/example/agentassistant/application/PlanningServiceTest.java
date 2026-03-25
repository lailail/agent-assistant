package com.example.agentassistant.application;

import com.example.agentassistant.application.service.PlanningService;
import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.infrastructure.llm.LlmGateway;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlanningServiceTest {

    private final PlanningService planningService = new PlanningService(new StubLlmGateway());

    @Test
    void shouldGenerateHeuristicPlanWithRelevantTools() {
        ExecutionPlan plan = planningService.createPlan(
                "帮我搜索 LangChain4j 的信息，然后保存成笔记和待办任务",
                true,
                List.of()
        );

        assertThat(plan.steps()).extracting("toolName")
                .contains("web_search", "local_notes", "task_store");
    }

    private static class StubLlmGateway implements LlmGateway {
        @Override
        public Optional<ExecutionPlan> plan(String input, List<com.example.agentassistant.domain.MemoryItem> memories) {
            return Optional.empty();
        }

        @Override
        public Optional<ExecutionPlan> replan(String input, com.example.agentassistant.domain.PlanStep failedStep, List<com.example.agentassistant.domain.PlanStep> completedSteps) {
            return Optional.empty();
        }

        @Override
        public String summarize(String input, ExecutionPlan plan, List<com.example.agentassistant.domain.ToolInvocationRecord> records, List<com.example.agentassistant.domain.MemoryItem> memories) {
            return "";
        }
    }
}
