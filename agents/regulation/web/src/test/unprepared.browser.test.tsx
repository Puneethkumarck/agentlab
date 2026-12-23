import { expect, test } from "vitest";

import { expectEveryRequestPrepared } from "./agent";

test("fails a test that sends a request without a prepared reply", async () => {
  await fetch("/v1/nothing-prepared").catch(() => undefined);

  expect(() => expectEveryRequestPrepared()).toThrow("GET /v1/nothing-prepared");
});
