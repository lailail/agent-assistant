package com.example.agentassistant.infrastructure.tool;

import com.example.agentassistant.domain.tool.AgentTool;
import com.example.agentassistant.domain.tool.ToolExecutionRequest;
import com.example.agentassistant.domain.tool.ToolExecutionResult;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PageFetchTool implements AgentTool {

    // 简单的 URL 正则，用来从用户输入里抓出网页地址。
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");
    private final HttpToolSupport http;

    public PageFetchTool(HttpToolSupport http) {
        this.http = http;
    }

    @Override
    public String name() {
        return "page_fetch";
    }

    @Override
    public String description() {
        return "Fetches a webpage and extracts its visible text content.";
    }

    @Override
    public ToolExecutionResult execute(ToolExecutionRequest request) {
        Matcher matcher = URL_PATTERN.matcher(request.userInput());
        if (!matcher.find()) {
            // 如果用户没有给 URL，这个工具就没法工作，直接返回失败结果。
            return new ToolExecutionResult(false, "No URL found in the input", "", Map.of());
        }
        String url = matcher.group();
        try {
            String text = http.fetchText(url);

            // 摘要只保留前 300 个字符，避免后续总结阶段拿到过长上下文。
            String summary = text.length() > 300 ? text.substring(0, 300) + "..." : text;
            return new ToolExecutionResult(true, summary, text, Map.of("url", url, "length", text.length()));
        } catch (Exception exception) {
            return new ToolExecutionResult(false, "Page fetch failed", exception.getMessage(), Map.of("url", url));
        }
    }
}
