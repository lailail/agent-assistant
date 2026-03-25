package com.example.agentassistant.application.stream;

public interface AgentExecutionListener {

    void onEvent(AgentStreamEvent event);

    static AgentExecutionListener noop() {
        return event -> {
        };
    }
}
