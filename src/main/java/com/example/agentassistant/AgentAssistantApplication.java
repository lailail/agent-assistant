package com.example.agentassistant;

import com.example.agentassistant.infrastructure.config.AgentProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AgentProperties.class)
public class AgentAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentAssistantApplication.class, args);
    }
}
