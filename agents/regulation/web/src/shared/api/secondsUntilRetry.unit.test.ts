import { expect, test } from "vitest";

import { secondsUntilRetry } from "./secondsUntilRetry";

test.each([
  ["1", 1],
  ["30", 30],
  ["0", 1],
  [null, 5],
  ["", 5],
  ["soon", 5],
  ["-3", 5],
  ["1.5", 5],
  ["99999999", 5],
  ["Wed, 23 Dec 2026 22:00:00 GMT", 5],
])("reads %j as %d seconds", (header, seconds) => {
  expect(secondsUntilRetry(header)).toBe(seconds);
});
