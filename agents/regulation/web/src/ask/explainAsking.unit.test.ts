import { readFileSync } from "node:fs";

import { expect, test } from "vitest";

import type { Failure } from "../shared/api/read";
import { endedReply } from "../test/runReply";
import { explainEnding, explainFailure } from "./explainAsking";

const LIST = readFileSync(new URL("../../../ERRORS.md", import.meta.url), "utf8");
const CODES = Array.from(LIST.matchAll(/^\| <a id="[a-z0-9-]+"><\/a>(\S+) \|/gm), ([, code]) =>
  String(code),
);

const failureWith = (code: string): Failure =>
  code === "AGL-REG-0203"
    ? { kind: "lawsNotStored", seconds: 5 }
    : { kind: "refused", code, runId: null };

const withoutCode = (sentence: string): string => sentence.replaceAll(/ \(AGL-REG-\d{4}\)/g, "");

test("finds every code a caller can see in the list", () => {
  const rows = LIST.split("\n").filter((line) => line.startsWith("| <a id="));

  expect(rows.length).toBeGreaterThan(0);
  expect(CODES).toHaveLength(rows.length);
});

test.each(CODES)("has a sentence of its own for %s", (code) => {
  const sentence = explainFailure(failureWith(code));

  const others = ["AGL-REG-9999", ...CODES.filter((other) => other !== code)].map((other) =>
    withoutCode(explainFailure(failureWith(other))),
  );
  expect(others).not.toContain(withoutCode(sentence));
});

test("gives an unknown code the general sentence", () => {
  const sentence = explainFailure({ kind: "refused", code: "AGL-REG-9999", runId: null });

  expect(sentence).toBe(
    "The question failed (AGL-REG-9999). It may still have cost money. To try again, ask again.",
  );
});

test("gives an ending with an unknown code the general sentence", () => {
  const sentence = explainEnding(endedReply("LOST", "AGL-REG-9999"));

  expect(sentence).toBe(
    "The agent ended without an answer (AGL-REG-9999). Ask again, or put the question another way.",
  );
});

test("names the missing part when no outside act is why", () => {
  const sentence = explainEnding({
    ...endedReply("NOT_FOUND", "AGL-REG-0005"),
    missingPart: "the rules on interest",
  });

  expect(sentence).toBe(
    "The laws held here do not answer the whole question (AGL-REG-0005).\nWhat is missing: the rules on interest",
  );
});
