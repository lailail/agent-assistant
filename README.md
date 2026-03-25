# Agent Assistant

一个面向 AI Agent 岗位作品集和面试演示的个人助手项目。当前版本已经从最初的 `CLI + REST API` MVP，升级为：

- `Spring Boot + LangChain4j` 后端 Agent 内核
- `React + Vite` 前端工作台
- `SSE` 流式执行体验
- `Planning / Tool Calling / Memory` 三类能力可视化

## 项目亮点

- `Planning`
  Agent 会先产出结构化执行计划，再逐步推进任务。
- `Tool Calling`
  支持多工具协作，并把工具调用轨迹、状态、耗时、输出摘要实时暴露给前端。
- `Memory`
  支持短期会话记忆与长期偏好记忆，前端可直接查看记忆命中并手动写入长期记忆。
- `Streaming UI`
  前端工作台会实时展示任务启动、计划创建、步骤状态变化、工具成功/失败、最终回答等事件。

## 技术栈

### 后端

- Java 17
- Spring Boot 3.3
- LangChain4j
- OpenAI-compatible API
- 文件型 JSON 存储
- SSE 流式事件接口

### 前端

- React 18
- Vite 5
- TypeScript

## 当前能力

### 1. Agent 执行接口

- `POST /agent/execute`
  同步执行，返回完整任务结果
- `POST /agent/execute/stream`
  流式执行，返回 `text/event-stream`
- `GET /agent/tools`
  返回当前可用工具列表

### 2. 任务与会话接口

- `GET /tasks/{id}`
  查看某次任务的完整计划、工具轨迹和最终输出
- `GET /sessions/{id}`
  查看当前会话的最近消息、最近任务和召回记忆

### 3. 记忆接口

- `POST /memory/notes`
  手动写入长期记忆
- `GET /memory/recall`
  查看某个 session 的记忆召回结果

## 内置工具

- `web_search`
- `page_fetch`
- `local_notes`
- `calendar`
- `task_store`
- `project_artifact`

## 前端工作台

前端位于 [frontend/package.json](d:/ai/AGENT/agent-assistant/frontend/package.json) 对应的 `frontend/` 目录，默认提供 4 个核心区域：

- 聊天区：发起任务、展示最终输出
- 规划面板：展示步骤列表与状态变化
- 工具轨迹面板：展示工具执行结果和异常
- 记忆面板：查看召回记忆并手动写入长期记忆

## 本地运行

### 1. 启动后端

```bash
mvn spring-boot:run
```

默认地址：

```text
http://localhost:8080
```

### 2. 启动前端

```bash
cd frontend
npm install
npm run dev
```

默认地址：

```text
http://localhost:5173
```

Vite 已配置代理，本地开发时会自动把 `/agent`、`/tasks`、`/sessions`、`/memory` 转发到后端。

### 3. CLI 模式

如果你想继续使用命令行模式：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--app.cli.enabled=true --app.cli.interactive=true"
```

## 模型配置

默认不开启真实模型调用，项目会自动回退到本地可演示模式。

在 [application.yml](d:/ai/AGENT/agent-assistant/src/main/resources/application.yml) 中配置：

```yaml
app:
  llm:
    enabled: true
    base-url: https://api.openai.com/v1
    api-key: ${OPENAI_API_KEY}
    model-name: gpt-4o-mini
    temperature: 0.2
```

## 开发模式配置

开发环境配置见 [application-dev.yml](d:/ai/AGENT/agent-assistant/src/main/resources/application-dev.yml)，可通过下面方式启动：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## 流式事件类型

当前 SSE 接口至少会推送以下事件：

- `task_started`
- `memory_recalled`
- `plan_created`
- `step_started`
- `step_updated`
- `tool_succeeded`
- `tool_failed`
- `replanned`
- `final_answer`
- `task_completed`
