package com.example.agentassistant.application;

import com.example.agentassistant.application.model.ExecuteAgentRequest;
import com.example.agentassistant.application.service.AgentOrchestratorService;
import com.example.agentassistant.domain.TaskExecutionResult;
import com.example.agentassistant.infrastructure.config.AgentProperties;
import java.util.Scanner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AgentCliRunner implements CommandLineRunner {

    // CLI 是给本地演示和快速验证用的，不依赖前端，也不需要手写 HTTP 请求。
    private final AgentProperties properties;
    private final AgentOrchestratorService agentOrchestratorService;

    public AgentCliRunner(AgentProperties properties, AgentOrchestratorService agentOrchestratorService) {
        this.properties = properties;
        this.agentOrchestratorService = agentOrchestratorService;
    }

    @Override
    public void run(String... args) {
        if (!properties.getCli().isEnabled()) {
            // 默认关闭 CLI，避免影响普通的 Web/API 启动方式。
            return;
        }

        if (properties.getCli().isInteractive()) {
            // 交互模式会持续读取终端输入，适合现场演示。
            Scanner scanner = new Scanner(System.in);
            while (true) {
                System.out.print("agent> ");
                String input = scanner.nextLine();
                if ("exit".equalsIgnoreCase(input) || "quit".equalsIgnoreCase(input)) {
                    break;
                }
                print(agentOrchestratorService.execute(new ExecuteAgentRequest("cli-session", input, true, true)));
            }
            return;
        }

        if (properties.getCli().getPrompt() != null && !properties.getCli().getPrompt().isBlank()) {
            // 非交互模式只执行一次，适合脚本化演示或 README 示例命令。
            print(agentOrchestratorService.execute(new ExecuteAgentRequest("cli-session", properties.getCli().getPrompt(), true, true)));
        }
    }

    private void print(TaskExecutionResult result) {
        // 输出尽量保留计划和结果，便于在命令行里直接看到 Agent 的思考框架。
        System.out.println("Task ID: " + result.taskId());
        System.out.println("Session ID: " + result.sessionId());
        System.out.println("Plan: " + result.plan().title());
        result.plan().steps().forEach(step -> System.out.println(" - " + step.toolName() + " :: " + step.objective()));
        System.out.println();
        System.out.println(result.finalAnswer());
        System.out.println();
    }
}
