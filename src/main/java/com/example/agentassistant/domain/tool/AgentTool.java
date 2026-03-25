package com.example.agentassistant.domain.tool;

public interface AgentTool {

    // 工具唯一名称，规划器和执行器都靠它来路由。
    String name();

    // 给人看的工具说明，可用于提示词或调试输出。
    String description();

    // 执行真正的工具逻辑，并统一返回标准结果对象。
    ToolExecutionResult execute(ToolExecutionRequest request);
}
