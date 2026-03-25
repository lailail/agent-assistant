package com.example.agentassistant.api;

import com.example.agentassistant.application.model.MemoryNoteRequest;
import com.example.agentassistant.application.service.LongTermMemoryService;
import com.example.agentassistant.application.view.AgentViewMapper;
import com.example.agentassistant.application.view.MemoryRecallView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/memory")
public class MemoryController {

    private final LongTermMemoryService longTermMemoryService;
    private final AgentViewMapper viewMapper;

    public MemoryController(LongTermMemoryService longTermMemoryService, AgentViewMapper viewMapper) {
        this.longTermMemoryService = longTermMemoryService;
        this.viewMapper = viewMapper;
    }

    @PostMapping("/notes")
    public MemoryRecallView saveNote(@Valid @RequestBody MemoryNoteRequest request) {
        return viewMapper.toMemoryRecallView(
                longTermMemoryService.saveNote(request.sessionId(), request.category(), request.content(), normalizeSource(request.source()))
        );
    }

    @GetMapping("/recall")
    public List<MemoryRecallView> recall(
            @RequestParam String sessionId,
            @RequestParam(required = false, defaultValue = "") String query
    ) {
        return longTermMemoryService.recall(sessionId, query).stream().map(viewMapper::toMemoryRecallView).toList();
    }

    private String normalizeSource(String source) {
        return source == null || source.isBlank() ? "manual-note" : source;
    }
}
