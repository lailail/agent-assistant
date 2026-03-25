package com.example.agentassistant.api;

import com.example.agentassistant.application.model.ExecuteAgentRequest;
import com.example.agentassistant.application.service.AgentOrchestratorService;
import com.example.agentassistant.application.view.AgentToolView;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.application.view.TaskExecutionView;
import com.example.agentassistant.infrastructure.tool.ToolRegistry;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/agent")
public class AgentController {

    private final AgentOrchestratorService agentOrchestratorService;
    private final ToolRegistry toolRegistry;
    private final AgentViewMapper viewMapper;

    public AgentController(
            AgentOrchestratorService agentOrchestratorService,
            ToolRegistry toolRegistry,
            AgentViewMapper viewMapper
    ) {
        this.agentOrchestratorService = agentOrchestratorService;
        this.toolRegistry = toolRegistry;
        this.viewMapper = viewMapper;
    }

    @PostMapping("/execute")
    public TaskExecutionView execute(@Valid @RequestBody ExecuteAgentRequest request) {
        return viewMapper.toTaskExecutionView(agentOrchestratorService.execute(request));
    }

    @PostMapping(path = "/execute/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter executeStream(@Valid @RequestBody ExecuteAgentRequest request) {
        SseEmitter emitter = new SseEmitter(0L);

        Thread thread = new Thread(() -> {
            try {
                agentOrchestratorService.executeStreaming(request, event -> {
                    try {
                        emitter.send(SseEmitter.event()
                                .name(event.type().name().toLowerCase())
                                .data(event));
                    } catch (IOException exception) {
                        throw new IllegalStateException("Failed to stream event", exception);
                    }
                });
                emitter.complete();
            } catch (Exception exception) {
                emitter.completeWithError(exception);
            }
        }, "agent-stream-" + System.currentTimeMillis());

        thread.start();
        return emitter;
    }

    @GetMapping("/tools")
    public java.util.List<AgentToolView> tools() {
        return toolRegistry.getTools().stream().map(viewMapper::toAgentToolView).toList();
    }
}
