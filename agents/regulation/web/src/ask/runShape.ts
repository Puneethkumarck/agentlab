import { z } from "zod";

import { actShape } from "../shared/acts/actsShape";

export const citationShape = z.object({
  address: z.string(),
  pinpoint: z.string(),
  text: z.string(),
});

export const claimShape = z.object({
  text: z.string(),
  citations: z.array(citationShape),
  jurisdictions: z.array(z.string()),
});

export const citedActShape = actShape.pick({
  key: true,
  shortName: true,
  version: true,
  origin: true,
  jurisdiction: true,
  notice: true,
  missingAmendments: true,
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
  // Not a list: a newer agent may end a run in a way this page does not know, with a code to show.
  outcome: z.string(),
  errorCode: z.string(),
  runId: z.uuid(),
  answer: z.null(),
  missingPart: z.string().nullable(),
  outsideAct: z.string().nullable(),
});

export const runShape = z.union([answeredShape, endedShape]);

export type Claim = z.infer<typeof claimShape>;
export type Answered = z.infer<typeof answeredShape>;
export type Ended = z.infer<typeof endedShape>;
export type Run = z.infer<typeof runShape>;
