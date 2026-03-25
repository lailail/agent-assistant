package com.example.agentassistant.infrastructure.llm;

import com.example.agentassistant.domain.ExecutionPlan;
import com.example.agentassistant.domain.MemoryItem;
import com.example.agentassistant.domain.PlanStep;
import com.example.agentassistant.domain.ToolInvocationRecord;
import java.util.List;
import java.util.Optional;

public interface LlmGateway {

    // 生成初始执行计划：把自然语言请求变成结构化步骤。
    Optional<ExecutionPlan> plan(String input, List<MemoryItem> memories);

    // 某一步失败后触发重规划，给执行器一个新的兜底步骤集合。
    Optional<ExecutionPlan> replan(String input, PlanStep failedStep, List<PlanStep> completedSteps);

    // 最终总结阶段会把计划、工具结果和记忆一起交给模型生成回答。
    String summarize(String input, ExecutionPlan plan, List<ToolInvocationRecord> records, List<MemoryItem> memories);
}
