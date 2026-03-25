package com.example.agentassistant.infrastructure.llm;

import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.domain.ToolInvocationRecord;
import com.example.agentassistant.infrastructure.config.AgentProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.openai.OpenAiChatModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LangChain4jLlmGateway implements LlmGateway {

    private static final Logger log = LoggerFactory.getLogger(LangChain4jLlmGateway.class);
    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final OpenAiChatModel chatModel;

    public LangChain4jLlmGateway(ObjectMapper objectMapper, AgentProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.chatModel = buildModel(properties);
    }

    @Override
    public Optional<ExecutionPlan> plan(String input, List<MemoryItem> memories) {
        if (chatModel == null) {
            // 未配置模型时返回 empty，让上层自然回退到启发式规划，而不是直接失败。
            return Optional.empty();
        }

        String prompt = """
                You are an AI planning engine. Return valid JSON only.
                Schema:
                {
                  "title": "string",
                  "steps": [{"objective":"string","toolName":"none|web_search|page_fetch|local_notes|calendar|task_store","rationale":"string"}]
                }
                User input: %s
                Memory hints: %s
                """.formatted(input, memories.stream().map(MemoryItem::content).toList());
        return parsePlan(call(prompt), false);
    }

    @Override
    public Optional<ExecutionPlan> replan(String input, PlanStep failedStep, List<PlanStep> completedSteps) {
        if (chatModel == null) {
            return Optional.empty();
        }
        String prompt = """
                You are replanning after a tool failure. Return valid JSON only.
                Schema:
                {
                  "title": "string",
                  "steps": [{"objective":"string","toolName":"none|web_search|page_fetch|local_notes|calendar|task_store","rationale":"string"}]
                }
                User input: %s
                Failed step: %s / %s
                Completed steps: %s
                """.formatted(input, failedStep.objective(), failedStep.toolName(),
                completedSteps.stream().map(PlanStep::objective).toList());
        return parsePlan(call(prompt), true);
    }

    @Override
    public String summarize(String input, ExecutionPlan plan, List<ToolInvocationRecord> records, List<MemoryItem> memories) {
        if (chatModel == null) {
            return fallbackSummary(input, plan, records, memories);
        }
        String prompt = """
                You are a helpful personal assistant. Produce a concise answer in markdown.
                User input: %s
                Plan title: %s
                Tool results: %s
                Recalled memories: %s
                """.formatted(
                input,
                plan.title(),
                records.stream().map(record -> record.toolName() + ": " + record.outputSummary()).toList(),
                memories.stream().map(MemoryItem::content).toList()
        );
        try {
            return call(prompt);
        } catch (Exception exception) {
            log.warn("Falling back to heuristic summary: {}", exception.getMessage());
            return fallbackSummary(input, plan, records, memories);
        }
    }

    private OpenAiChatModel buildModel(AgentProperties properties) {
        if (!properties.getLlm().isEnabled() || properties.getLlm().getApiKey() == null || properties.getLlm().getApiKey().isBlank()) {
            // 项目必须支持无密钥启动，方便本地开发、测试和面试演示。
            return null;
        }
        return OpenAiChatModel.builder()
                .apiKey(properties.getLlm().getApiKey())
                .baseUrl(properties.getLlm().getBaseUrl())
                .modelName(properties.getLlm().getModelName())
                .temperature(properties.getLlm().getTemperature())
                .logRequests(true)
                .logResponses(true)
                .build();
    }

    private String call(String prompt) {
        return chatModel.chat(prompt);
    }

    private Optional<ExecutionPlan> parsePlan(String raw, boolean replanned) {
        try {
            // 规划结果要求严格 JSON，目的是让后续执行阶段始终按结构化数据驱动。
            JsonNode root = objectMapper.readTree(raw);
            String title = root.path("title").asText("LLM execution plan");
            List<PlanStep> steps = new ArrayList<>();
            for (JsonNode step : root.withArray("steps")) {
                steps.add(new PlanStep(
                        "step-" + UUID.randomUUID().toString().substring(0, 8),
                        step.path("objective").asText(),
                        step.path("toolName").asText("none"),
                        step.path("rationale").asText()
                ));
            }
            if (steps.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new ExecutionPlan(title, steps, replanned));
        } catch (JsonProcessingException exception) {
            log.warn("Failed to parse plan response: {}", raw);
            return Optional.empty();
        }
    }

    private String fallbackSummary(String input, ExecutionPlan plan, List<ToolInvocationRecord> records, List<MemoryItem> memories) {
        // 这个兜底总结保证项目在离线或未配置密钥时仍然可用。
        StringBuilder builder = new StringBuilder();
        builder.append("## Final Answer\n");
        builder.append("Request: ").append(input).append("\n\n");
        builder.append("Plan: ").append(plan.title()).append("\n");
        for (ToolInvocationRecord record : records) {
            builder.append("- ").append(record.toolName()).append(" -> ").append(record.outputSummary()).append("\n");
        }
        if (!memories.isEmpty()) {
            builder.append("\nRecalled memory: ").append(memories.get(0).content()).append("\n");
        }
        builder.append("\nThis response was generated using fallback summarization because an LLM was not configured.");
        return builder.toString();
    }
}
