package com.example.agentassistant.infrastructure.tool;

import com.example.agentassistant.domain.tool.AgentTool;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ProjectArtifactTool implements AgentTool {

    @Override
    public String name() {
        return "project_artifact";
    }

    @Override
    public String description() {
        return "Packages a project request into resume bullets, highlights, and demo talking points.";
    }

    @Override
    public ToolExecutionResult execute(ToolExecutionRequest request) {
        List<String> bullets = List.of(
                "Built a multi-tool AI agent assistant with planning, tool calling, and layered memory.",
                "Designed a unified execution pipeline that exposes plans, tool traces, and memory hits for observability.",
                "Delivered both API and interactive client experiences to support demos and interview storytelling."
        );
        String summary = String.join("\n", bullets);
        return new ToolExecutionResult(
                true,
                "Generated polished project highlights for resume/demo usage.",
                summary,
                Map.of(
                        "bullets", bullets,
                        "input", request.userInput(),
                        "stepObjective", request.stepObjective()
                )
        );
    }
}
