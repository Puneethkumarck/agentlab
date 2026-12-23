import { expect, test } from "vitest";

import { takeUnprepared } from "./agent";

test("notes a request without a prepared reply", async () => {
  await fetch("/v1/nothing-prepared").catch(() => undefined);

  const unprepared = takeUnprepared();

  expect(unprepared).toEqual(["GET /v1/nothing-prepared"]);
});
