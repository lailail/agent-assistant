export type ExecuteRequest = {
  sessionId: string;
  input: string;
  enablePlanning: boolean;
  enableMemory: boolean;
};

export type PlanStepView = {
  id: string;
  objective: string;
  toolName: string;
  rationale: string;
  status: string;
};

export type PlanView = {
  title: string;
  steps: PlanStepView[];
  replanned: boolean;
};

export type ToolInvocationView = {
  stepId: string;
  toolName: string;
  status: string;
  inputSummary: string;
  outputSummary: string;
  errorMessage: string | null;
  durationMs: number;
  timestamp: string;
  payload: Record<string, unknown>;
};

export type MemoryRecallView = {
  id: string;
  category: string;
  content: string;
  source: string;
  createdAt: string;
  manual: boolean;
};

export type TaskExecutionView = {
  taskId: string;
  sessionId: string;
  status: string;
  finalAnswer: string;
  plan: PlanView;
  toolInvocations: ToolInvocationView[];
  recalledMemories: MemoryRecallView[];
  createdAt: string;
  completedAt: string;
};

export type SessionView = {
  sessionId: string;
  recentMessages: string[];
  recentTaskIds: string[];
  recentTasks: TaskExecutionView[];
  recalledMemories: MemoryRecallView[];
  updatedAt: string;
};

export type AgentToolView = {
  name: string;
  description: string;
};

export type AgentStreamEvent = {
  type: string;
  timestamp: string;
  data: unknown;
};

export type ChatMessage = {
  id: string;
  role: "user" | "assistant" | "system";
  content: string;
};
