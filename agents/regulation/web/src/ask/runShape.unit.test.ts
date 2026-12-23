import { expect, test } from "vitest";

import { runShape } from "./runShape";

const run = { runId: "0b9f4f9e-52a5-4d0c-9d3e-0f6f1c9a7b11", missingPart: null, outsideAct: null };

test.each([
  ["an answer without its claims", { ...run, outcome: "ANSWERED", errorCode: null, answer: null }],
  ["an ending without its code", { ...run, outcome: "TIMEOUT", errorCode: null, answer: null }],
])("refuses %s", (_what, reply) => {
  expect(runShape.safeParse(reply).success).toBe(false);
});

test("reads an ending of a newer agent", () => {
  const reply = { ...run, outcome: "LOST", errorCode: "AGL-REG-0099", answer: null };

  expect(runShape.safeParse(reply).success).toBe(true);
});
