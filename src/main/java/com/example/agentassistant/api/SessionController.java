package com.example.agentassistant.api;

import com.example.agentassistant.application.service.SessionMemoryService;
import com.example.agentassistant.application.service.TaskStoreService;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.application.view.SessionView;
import com.example.agentassistant.domain.SessionSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sessions")
public class SessionController {

    private final SessionMemoryService sessionMemoryService;
    private final TaskStoreService taskStoreService;
    private final AgentViewMapper viewMapper;

    public SessionController(
            SessionMemoryService sessionMemoryService,
            TaskStoreService taskStoreService,
            AgentViewMapper viewMapper
    ) {
        this.sessionMemoryService = sessionMemoryService;
        this.taskStoreService = taskStoreService;
        this.viewMapper = viewMapper;
    }

    @GetMapping("/{id}")
    public SessionView getSession(@PathVariable("id") String id) {
        SessionSnapshot snapshot = sessionMemoryService.snapshot(id);
        return viewMapper.toSessionView(snapshot, taskStoreService.findBySession(id));
    }
}
