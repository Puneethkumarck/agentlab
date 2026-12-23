import { expect, test } from "vitest";

import { problemWith } from "./problemWith";

const LIMITS = { longest: 2000, whenBlank: "Type something." };

test.each(["lantern", ` ${"a".repeat(2000)} `])("accepts what the agent can read", (text) => {
  expect(problemWith(text, LIMITS)).toBeNull();
});

test.each(["", "   ", "\n\t"])("asks for a text when there is none: %j", (text) => {
  expect(problemWith(text, LIMITS)).toBe("Type something.");
});

test("names the limit when a text is too long", () => {
  expect(problemWith("a".repeat(2001), LIMITS)).toBe("Use at most 2,000 characters.");
});
