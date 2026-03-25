import { startTransition, useEffect, useMemo, useState } from "react";
import {
  executeTask,
  getSession,
  getTools,
  recallMemory,
  saveMemoryNote,
  streamTask
} from "./lib/api";
import type {
  AgentStreamEvent,
  AgentToolView,
  ChatMessage,
  MemoryRecallView,
  PlanView,
  TaskExecutionView,
  ToolInvocationView
} from "./types";

const sessionSeed = `demo-${Math.random().toString(36).slice(2, 8)}`;

export default function App() {
  const [sessionId, setSessionId] = useState(() => localStorage.getItem("agent-session-id") ?? sessionSeed);
  const [prompt, setPrompt] = useState("帮我搜索 LangChain4j 的核心概念，并拆成一个适合简历展示的 AI Agent 项目推进任务。");
  const [memoryInput, setMemoryInput] = useState("我偏好 Java 技术栈、工程化表达和适合面试讲述的项目包装。");
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: "intro",
      role: "system",
      content: "这是一个用于演示 Planning、Tool Calling、Memory 的 Agent 工作台。你可以直接发任务，看计划、工具轨迹和记忆命中如何实时变化。"
    }
  ]);
  const [plan, setPlan] = useState<PlanView | null>(null);
  const [toolInvocations, setToolInvocations] = useState<ToolInvocationView[]>([]);
  const [recalledMemories, setRecalledMemories] = useState<MemoryRecallView[]>([]);
  const [recentTasks, setRecentTasks] = useState<TaskExecutionView[]>([]);
  const [tools, setTools] = useState<AgentToolView[]>([]);
  const [isRunning, setIsRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [modeLabel, setModeLabel] = useState("SSE streaming");

  useEffect(() => {
    localStorage.setItem("agent-session-id", sessionId);
  }, [sessionId]);

  useEffect(() => {
    void Promise.all([getTools(), getSession(sessionId), recallMemory(sessionId)])
      .then(([toolList, session, memoryList]) => {
        setTools(toolList);
        setRecentTasks(session.recentTasks);
        setRecalledMemories(memoryList);
      })
      .catch((cause: unknown) => {
        setError(cause instanceof Error ? cause.message : "初始化工作台失败");
      });
  }, [sessionId]);

  const lastAnswer = useMemo(
    () => [...messages].reverse().find((message) => message.role === "assistant")?.content ?? "",
    [messages]
  );

  async function handleSubmit() {
    if (!prompt.trim() || isRunning) {
      return;
    }

    setError(null);
    setModeLabel("SSE streaming");
    setIsRunning(true);
    setPlan(null);
    setToolInvocations([]);
    setMessages((current) => [
      ...current,
      { id: crypto.randomUUID(), role: "user", content: prompt.trim() },
      { id: "assistant-live", role: "assistant", content: "正在规划任务..." }
    ]);

    try {
      await streamTask(
        {
          sessionId,
          input: prompt.trim(),
          enablePlanning: true,
          enableMemory: true
        },
        {
          onFallback: () => setModeLabel("sync fallback"),
          onEvent: (event) => {
            startTransition(() => {
              consumeEvent(event);
            });
          }
        }
      );
      const session = await getSession(sessionId);
      setRecentTasks(session.recentTasks);
    } catch (cause: unknown) {
      setError(cause instanceof Error ? cause.message : "任务执行失败");
    } finally {
      setIsRunning(false);
    }
  }

  function consumeEvent(event: AgentStreamEvent) {
    switch (event.type) {
      case "memory_recalled":
        setRecalledMemories((event.data as MemoryRecallView[]) ?? []);
        break;
      case "plan_created":
      case "replanned":
        setPlan(event.data as PlanView);
        break;
      case "step_started":
      case "step_updated":
        setPlan((current) => updatePlanStep(current, event.data as { id: string; status: string }));
        break;
      case "tool_succeeded":
      case "tool_failed":
        setToolInvocations((current) => [...current, event.data as ToolInvocationView]);
        break;
      case "final_answer":
        setMessages((current) => replaceLiveAssistant(current, String((event.data as { finalAnswer: string }).finalAnswer ?? "")));
        break;
      case "task_completed": {
        const task = event.data as TaskExecutionView;
        setPlan(task.plan);
        setToolInvocations(task.toolInvocations);
        setRecalledMemories(task.recalledMemories);
        setRecentTasks((current) => [task, ...current.filter((item) => item.taskId !== task.taskId)].slice(0, 10));
        setMessages((current) => replaceLiveAssistant(current, task.finalAnswer));
        break;
      }
      default:
        break;
    }
  }

  async function handleSaveMemory() {
    if (!memoryInput.trim()) {
      return;
    }

    try {
      const item = await saveMemoryNote({
        sessionId,
        category: "preference",
        content: memoryInput.trim(),
        source: "manual-note"
      });
      setRecalledMemories((current) => [item, ...current]);
      setMemoryInput("");
    } catch (cause: unknown) {
      setError(cause instanceof Error ? cause.message : "写入记忆失败");
    }
  }

  async function handleQuickDemo() {
    setPrompt("请记住我偏好 Java 工程项目，然后搜索适合简历展示的 AI Agent 亮点，并生成 3 条项目卖点。");
  }

  return (
    <div className="app-shell">
      <aside className="hero-panel">
        <div className="hero-badge">Agent Assistant Workbench</div>
        <h1>把 Agent 的规划、工具和记忆完整摊开给你看</h1>
        <p className="hero-copy">
          这个工作台不是普通聊天框，而是一个可以实时观察 Agent 如何规划、如何调用工具、如何命中记忆的演示界面。
        </p>
        <div className="hero-actions">
          <button className="ghost-button" onClick={handleQuickDemo}>填充演示任务</button>
          <div className="mode-chip">{modeLabel}</div>
        </div>
        <section className="hero-section">
          <h2>当前会话</h2>
          <input className="session-input" value={sessionId} onChange={(event) => setSessionId(event.target.value)} />
        </section>
        <section className="hero-section">
          <h2>内置工具</h2>
          <div className="tool-grid">
            {tools.map((tool) => (
              <article key={tool.name} className="tool-card">
                <strong>{tool.name}</strong>
                <p>{tool.description}</p>
              </article>
            ))}
          </div>
        </section>
      </aside>

      <main className="workbench">
        <section className="chat-panel panel">
          <header className="panel-header">
            <div>
              <h2>任务对话</h2>
              <p>直接输入复合任务，界面会优先走流式执行。</p>
            </div>
          </header>

          <div className="chat-feed">
            {messages.map((message) => (
              <article key={message.id} className={`chat-bubble ${message.role}`}>
                <span className="role-label">{message.role}</span>
                <div className="bubble-content">{message.content}</div>
              </article>
            ))}
          </div>

          <div className="composer">
            <textarea
              value={prompt}
              onChange={(event) => setPrompt(event.target.value)}
              rows={4}
              placeholder="例如：帮我搜索资料、拆分执行步骤，并输出适合简历的项目亮点"
            />
            <button className="primary-button" onClick={handleSubmit} disabled={isRunning}>
              {isRunning ? "执行中..." : "发起 Agent 任务"}
            </button>
          </div>

          {error ? <div className="error-box">{error}</div> : null}
        </section>

        <section className="panel-grid">
          <section className="panel">
            <header className="panel-header">
              <div>
                <h2>规划面板</h2>
                <p>展示当前任务的计划结构与步骤状态。</p>
              </div>
            </header>
            {plan ? (
              <div className="plan-panel">
                <h3>{plan.title}</h3>
                <div className="plan-list">
                  {plan.steps.map((step) => (
                    <article key={step.id} className={`plan-step status-${step.status.toLowerCase()}`}>
                      <div className="step-topline">
                        <strong>{step.objective}</strong>
                        <span>{step.status}</span>
                      </div>
                      <p>{step.rationale}</p>
                      <code>{step.toolName}</code>
                    </article>
                  ))}
                </div>
              </div>
            ) : (
              <div className="empty-state">任务开始后，这里会展示结构化计划。</div>
            )}
          </section>

          <section className="panel">
            <header className="panel-header">
              <div>
                <h2>工具轨迹</h2>
                <p>每次调用的状态、摘要和耗时都会写在这里。</p>
              </div>
            </header>
            <div className="trace-list">
              {toolInvocations.length === 0 ? (
                <div className="empty-state">等待工具执行...</div>
              ) : (
                toolInvocations.map((tool, index) => (
                  <article key={`${tool.stepId}-${index}`} className={`trace-item trace-${tool.status.toLowerCase()}`}>
                    <div className="step-topline">
                      <strong>{tool.toolName}</strong>
                      <span>{tool.status}</span>
                    </div>
                    <p>{tool.outputSummary}</p>
                    <small>{tool.durationMs} ms</small>
                    {tool.errorMessage ? <pre>{tool.errorMessage}</pre> : null}
                  </article>
                ))
              )}
            </div>
          </section>

          <section className="panel">
            <header className="panel-header">
              <div>
                <h2>记忆面板</h2>
                <p>可查看召回的长期记忆，也能手动写入新的偏好。</p>
              </div>
            </header>
            <div className="memory-editor">
              <textarea
                value={memoryInput}
                onChange={(event) => setMemoryInput(event.target.value)}
                rows={3}
                placeholder="例如：我偏好 Java、强调工程化表达、希望输出简历友好的项目卖点"
              />
              <button className="secondary-button" onClick={handleSaveMemory}>写入长期记忆</button>
            </div>
            <div className="memory-list">
              {recalledMemories.length === 0 ? (
                <div className="empty-state">当前会话还没有命中记忆。</div>
              ) : (
                recalledMemories.map((memory) => (
                  <article key={memory.id} className="memory-item">
                    <div className="step-topline">
                      <strong>{memory.category}</strong>
                      <span>{memory.manual ? "manual" : "auto"}</span>
                    </div>
                    <p>{memory.content}</p>
                    <small>{memory.source}</small>
                  </article>
                ))
              )}
            </div>
          </section>

          <section className="panel">
            <header className="panel-header">
              <div>
                <h2>历史任务</h2>
                <p>点击即可重新查看当前 session 的最近执行结果。</p>
              </div>
            </header>
            <div className="history-list">
              {recentTasks.length === 0 ? (
                <div className="empty-state">当前会话还没有任务历史。</div>
              ) : (
                recentTasks.map((task) => (
                  <button
                    key={task.taskId}
                    className="history-card"
                    onClick={() => {
                      setPlan(task.plan);
                      setToolInvocations(task.toolInvocations);
                      setRecalledMemories(task.recalledMemories);
                      setMessages((current) => [
                        ...current,
                        { id: crypto.randomUUID(), role: "assistant", content: task.finalAnswer }
                      ]);
                    }}
                  >
                    <strong>{task.taskId}</strong>
                    <span>{task.status}</span>
                    <p>{task.finalAnswer.slice(0, 96)}...</p>
                  </button>
                ))
              )}
            </div>
          </section>
        </section>
      </main>

      <aside className="summary-panel panel">
        <header className="panel-header">
          <div>
            <h2>演示摘要</h2>
            <p>当前助手最近一次输出的结果摘要。</p>
          </div>
        </header>
        <div className="summary-box">{lastAnswer || "还没有最终回答。"}</div>
      </aside>
    </div>
  );
}

function updatePlanStep(current: PlanView | null, nextStep: { id: string; status: string }): PlanView | null {
  if (!current) {
    return current;
  }

  return {
    ...current,
    steps: current.steps.map((step) => (step.id === nextStep.id ? { ...step, status: nextStep.status } : step))
  };
}

function replaceLiveAssistant(messages: ChatMessage[], content: string): ChatMessage[] {
  const next = [...messages];
  const index = next.findIndex((message) => message.id === "assistant-live");
  if (index >= 0) {
    next[index] = { id: crypto.randomUUID(), role: "assistant", content };
    return next;
  }
  return [...next, { id: crypto.randomUUID(), role: "assistant", content }];
}
