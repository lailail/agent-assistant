package com.example.agentassistant.infrastructure.tool;

import com.example.agentassistant.domain.tool.AgentTool;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class WebSearchTool implements AgentTool {

    // 搜索工具负责补充外部公开信息，是最常用的通用工具之一。
    private final HttpToolSupport http;

    public WebSearchTool(HttpToolSupport http) {
        this.http = http;
    }

    @Override
    public String name() {
        return "web_search";
    }

    @Override
    public String description() {
        return "Searches public web information using DuckDuckGo instant answer API.";
    }

    @Override
    public ToolExecutionResult execute(ToolExecutionRequest request) {
        try {
            // 这里直接把用户输入当搜索词，适合 MVP 阶段快速演示。
            String url = "https://api.duckduckgo.com/?q=" + http.encode(request.userInput()) + "&format=json&no_html=1&skip_disambig=1";
            JsonNode node = http.getJson(url);
            String abstractText = node.path("AbstractText").asText();
            String heading = node.path("Heading").asText();

            // DuckDuckGo 不一定总能返回摘要，所以这里准备一个兜底文案。
            String summary = !abstractText.isBlank() ? abstractText : "No direct abstract found; inspect related topics.";
            Map<String, Object> payload = new HashMap<>();
            payload.put("heading", heading);
            payload.put("abstractUrl", node.path("AbstractURL").asText());
            payload.put("relatedTopicsCount", node.path("RelatedTopics").size());

            // rawOutput 保存原始返回，summary 保存给上层汇总用的短摘要。
            return new ToolExecutionResult(true, summary, node.toPrettyString(), payload);
        } catch (Exception exception) {
            // 工具失败时不抛异常到最外层，而是封装成失败结果交给编排器处理。
            return new ToolExecutionResult(false, "Search failed", exception.getMessage(), Map.of("error", exception.getClass().getSimpleName()));
        }
    }
}
