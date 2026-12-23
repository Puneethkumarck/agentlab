import { z } from "zod";

import { actShape } from "../shared/acts/actsShape";

export const citationShape = z.object({
  address: z.string(),
  pinpoint: z.string(),
  text: z.string(),
});

export const claimShape = z.object({ text: z.string(), citations: z.array(citationShape) });

export const citedActShape = actShape.pick({
  key: true,
  shortName: true,
  version: true,
  origin: true,
});

export const answerShape = z.object({
  claims: z.array(claimShape),
  acts: z.array(citedActShape),
  notice: z.string(),
});

export const answeredShape = z.object({
  outcome: z.literal("ANSWERED"),
  errorCode: z.null(),
  runId: z.uuid(),
  answer: answerShape,
  missingPart: z.null(),
  outsideAct: z.null(),
});

export const endedShape = z.object({
  outcome: z.enum([
    "NOT_FOUND",
    "INVALID_ANSWER",
    "STEP_LIMIT",
    "BUDGET_EXHAUSTED",
    "TIMEOUT",
    "STAGNATED",
    "GUARD_TRIPPED",
    "MODEL_REFUSED",
  ]),
  errorCode: z.string(),
  runId: z.uuid(),
  answer: z.null(),
  missingPart: z.string().nullable(),
  outsideAct: z.string().nullable(),
});

export const questionShape = z.discriminatedUnion("outcome", [answeredShape, endedShape]);

export type Claim = z.infer<typeof claimShape>;
export type Answered = z.infer<typeof answeredShape>;
export type Ended = z.infer<typeof endedShape>;
export type Question = z.infer<typeof questionShape>;
