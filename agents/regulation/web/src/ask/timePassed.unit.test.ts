import { expect, test } from "vitest";

import { timePassed } from "./timePassed";

test.each([
  [0, "0:00"],
  [999, "0:00"],
  [7_400, "0:07"],
  [65_000, "1:05"],
  [120_000, "2:00"],
  [-50, "0:00"],
])("shows %d ms as %s", (milliseconds, shown) => {
  expect(timePassed(milliseconds)).toBe(shown);
});
