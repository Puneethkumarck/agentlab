import { expect, test } from "vitest";

import { problemWith } from "./problemWith";

test.each(["lantern", ` ${"a".repeat(400)} `])("accepts words the agent can read", (words) => {
  expect(problemWith(words)).toBeNull();
});

test.each(["", "   ", "\n\t"])("asks for words when there are none: %j", (words) => {
  expect(problemWith(words)).toBe("Type some words to search for.");
});

test("says how long too many words are", () => {
  expect(problemWith("a".repeat(412))).toBe("Use at most 400 characters. These are 412.");
});
