import { z } from "zod";

export type Failure =
  | { kind: "unreachable" }
  | { kind: "refused"; code: string | null }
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
export async function read<T>(path: string, shape: z.ZodType<T>): Promise<T> {
  const response = await fetch(path).catch(() => {
    throw new AgentFailure({ kind: "unreachable" });
  });
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const refusal = refusalShape.safeParse(body);
    throw new AgentFailure({ kind: "refused", code: refusal.data?.code ?? null });
  }
  const reply = shape.safeParse(body);
  if (!reply.success) {
    throw new AgentFailure({ kind: "notUnderstood" });
  }
  return reply.data;
}
