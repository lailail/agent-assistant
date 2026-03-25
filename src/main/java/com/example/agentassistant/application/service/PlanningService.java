package com.example.agentassistant.application.service;

import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.infrastructure.llm.LlmGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PlanningService {

    private final LlmGateway llmGateway;

    public PlanningService(LlmGateway llmGateway) {
        this.llmGateway = llmGateway;
    }

    public ExecutionPlan createPlan(String input, boolean enablePlanning, List<MemoryItem> memories) {
        if (!enablePlanning) {
            return new ExecutionPlan(
                    "Direct response",
                    List.of(new PlanStep(stepId(), "Answer the user directly with available context", "none", "Planning disabled")),
                    false
            );
        }

        // 优先让模型产出结构化计划；如果没有模型或解析失败，再退回启发式规划。
        return llmGateway.plan(input, memories).orElseGet(() -> heuristicPlan(input, false));
    }

    public ExecutionPlan replan(String input, PlanStep failedStep, List<PlanStep> completedSteps) {
        // 重规划和初始规划保持同样的输出结构，执行器就不需要写两套逻辑。
        return llmGateway.replan(input, failedStep, completedSteps)
                .orElseGet(() -> heuristicPlan(input + " fallback", true));
    }

    public ExecutionPlan heuristicPlan(String input, boolean replanned) {
        String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
        List<PlanStep> steps = new ArrayList<>();

        // 先明确任务目标，再做任何副作用操作，能让 UI 里的执行轨迹更清晰。
        steps.add(new PlanStep(stepId(), "Clarify the user goal and identify required outputs", "none", "Anchor the task before execution"));

        if (containsAny(normalized, "http://", "https://", "url", "网页", "页面", "link")) {
            steps.add(new PlanStep(stepId(), "Fetch and summarize the referenced webpage", "page_fetch", "A URL or page reference is present"));
        }
        if (containsAny(normalized, "search", "find", "research", "查找", "搜索", "最新", "news")) {
            steps.add(new PlanStep(stepId(), "Search for external information related to the request", "web_search", "The task depends on external information"));
        }
        if (containsAny(normalized, "note", "notes", "记住", "笔记", "knowledge")) {
            steps.add(new PlanStep(stepId(), "Read or save local notes that support the task", "local_notes", "The request references notes or durable knowledge"));
        }
        if (containsAny(normalized, "calendar", "schedule", "meeting", "日程", "安排", "会议")) {
            steps.add(new PlanStep(stepId(), "Inspect or update the calendar based on the request", "calendar", "The request looks schedule-related"));
        }
        if (containsAny(normalized, "task", "todo", "plan", "任务", "待办", "拆解")) {
            steps.add(new PlanStep(stepId(), "Create or update structured tasks for follow-up", "task_store", "The request includes actionable work"));
        }
        if (containsAny(normalized, "resume", "简历", "项目亮点", "项目卖点", "亮点")) {
            steps.add(new PlanStep(stepId(), "Generate polished project highlights and resume bullets", "project_artifact", "The request asks for project packaging or resume output"));
        }
        if (steps.size() == 1) {
            steps.add(new PlanStep(stepId(), "Search for supporting information to improve the answer", "web_search", "Fallback to external search for richer context"));
        }

        steps.add(new PlanStep(stepId(), "Synthesize the gathered context into the final answer", "none", "Summarize results for the user"));
        return new ExecutionPlan("Personal assistant execution plan", steps, replanned);
    }

    private boolean containsAny(String input, String... candidates) {
        for (String candidate : candidates) {
            if (input.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private String stepId() {
        return "step-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
