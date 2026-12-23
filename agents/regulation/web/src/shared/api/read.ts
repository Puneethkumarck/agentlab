import { z } from "zod";

import { secondsUntilRetry } from "./secondsUntilRetry";

const LAWS_NOT_STORED = "AGL-REG-0203";

export type Failure =
  | { kind: "unreachable" }
  | { kind: "lawsNotStored"; seconds: number }
  | { kind: "refused"; code: string | null; runId: string | null }
  | { kind: "notUnderstood" };

export class AgentFailure extends Error {
  readonly failure: Failure;

  constructor(failure: Failure) {
    super(failure.kind);
    this.name = "AgentFailure";
    this.failure = failure;
  }
}

export const refusalShape = z.object({
  code: z.string(),
  status: z.string(),
  message: z.string(),
  details: z
    .object({
      documentLink: z.string().nullish(),
      errors: z.record(z.string(), z.array(z.string())).nullish(),
    })
    .nullish(),
});

export type Refusal = z.infer<typeof refusalShape>;

/** Reads one reply of the agent in the given shape, or throws an AgentFailure. */
export function read<T>(path: string, shape: z.ZodType<T>): Promise<T> {
  return call(path, {}, shape);
}

/** Sends a body to the agent and reads its reply as `read` does, unless it is given up. */
export function send<T>(
  path: string,
  body: unknown,
  shape: z.ZodType<T>,
  givenUp: AbortSignal | null = null,
): Promise<T> {
  const headers = { "Content-Type": "application/json" };
  const request = { method: "POST", headers, body: JSON.stringify(body), signal: givenUp };
  return call(path, request, shape);
}

async function call<T>(path: string, request: RequestInit, shape: z.ZodType<T>): Promise<T> {
  const response = await fetch(path, request).catch(() => {
    throw new AgentFailure({ kind: "unreachable" });
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const refusal = refusalShape.safeParse(body).data;
    const code = refusal?.code ?? null;
    const runId = refusal?.details?.errors?.["runId"]?.[0] ?? null;
    throw new AgentFailure(
      code === LAWS_NOT_STORED
        ? { kind: "lawsNotStored", seconds: secondsUntilRetry(response.headers.get("Retry-After")) }
        : { kind: "refused", code, runId },
    );
  }
  const reply = shape.safeParse(body);
  if (!reply.success) {
    throw new AgentFailure({ kind: "notUnderstood" });
  }
  return reply.data;
}
