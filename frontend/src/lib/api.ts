import type {
  AgentStreamEvent,
  AgentToolView,
  ExecuteRequest,
  MemoryRecallView,
  SessionView,
  TaskExecutionView
} from "../types";

async function fetchJson<T>(input: RequestInfo, init?: RequestInit): Promise<T> {
  const response = await fetch(input, {
    headers: {
      "Content-Type": "application/json",
      ...(init?.headers ?? {})
    },
    ...init
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || `Request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

export function executeTask(request: ExecuteRequest): Promise<TaskExecutionView> {
  return fetchJson<TaskExecutionView>("/agent/execute", {
    method: "POST",
    body: JSON.stringify(request)
  });
}

export async function streamTask(
  request: ExecuteRequest,
  handlers: {
    onEvent: (event: AgentStreamEvent) => void;
    onFallback?: () => void;
  }
): Promise<void> {
  const response = await fetch("/agent/execute/stream", {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify(request)
  });

  const contentType = response.headers.get("content-type") ?? "";
  if (!response.ok || !contentType.includes("text/event-stream") || !response.body) {
    handlers.onFallback?.();
    const fallback = await executeTask(request);
    handlers.onEvent({
      type: "task_completed",
      timestamp: new Date().toISOString(),
      data: fallback
    });
    return;
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  while (true) {
    const { done, value } = await reader.read();
    if (done) {
      break;
    }

    buffer += decoder.decode(value, { stream: true });
    const parts = buffer.split("\n\n");
    buffer = parts.pop() ?? "";

    for (const raw of parts) {
      const event = parseSseChunk(raw);
      if (event) {
        handlers.onEvent(event);
      }
    }
  }
}

function parseSseChunk(chunk: string): AgentStreamEvent | null {
  const lines = chunk.split("\n");
  let eventName = "message";
  let data = "";

  for (const line of lines) {
    if (line.startsWith("event:")) {
      eventName = line.slice(6).trim();
    }
    if (line.startsWith("data:")) {
      data += line.slice(5).trim();
    }
  }

  if (!data) {
    return null;
  }

  const parsed = JSON.parse(data) as AgentStreamEvent;
  return {
    ...parsed,
    type: parsed.type?.toLowerCase?.() ?? eventName
  };
}

export function getSession(sessionId: string): Promise<SessionView> {
  return fetchJson<SessionView>(`/sessions/${sessionId}`);
}

export function getTask(taskId: string): Promise<TaskExecutionView> {
  return fetchJson<TaskExecutionView>(`/tasks/${taskId}`);
}

export function getTools(): Promise<AgentToolView[]> {
  return fetchJson<AgentToolView[]>("/agent/tools");
}

export function recallMemory(sessionId: string, query = ""): Promise<MemoryRecallView[]> {
  const search = new URLSearchParams({ sessionId, query });
  return fetchJson<MemoryRecallView[]>(`/memory/recall?${search.toString()}`);
}

export function saveMemoryNote(payload: {
  sessionId: string;
  category: string;
  content: string;
  source?: string;
}): Promise<MemoryRecallView> {
  return fetchJson<MemoryRecallView>("/memory/notes", {
    method: "POST",
    body: JSON.stringify(payload)
  });
}
