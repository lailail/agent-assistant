package com.example.agentassistant.api;

import com.example.agentassistant.application.service.TaskStoreService;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.application.view.TaskExecutionView;
import com.example.agentassistant.domain.TaskExecutionResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskStoreService taskStoreService;
    private final AgentViewMapper viewMapper;

    public TaskController(TaskStoreService taskStoreService, AgentViewMapper viewMapper) {
        this.taskStoreService = taskStoreService;
        this.viewMapper = viewMapper;
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public TaskExecutionView getTask(@PathVariable("id") String id) {
        TaskExecutionResult result = taskStoreService.findById(id);
        if (result == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found");
        }
        return viewMapper.toTaskExecutionView(result);
    }
}
