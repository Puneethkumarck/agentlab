import { afterEach, expect, test, vi } from "vitest";
import { z } from "zod";

import { refusalReply } from "../../test/refusalReply";
import { read } from "./read";

const shape = z.object({ name: z.string() });

const replyWith = (body: string, status = 200) => {
  vi.stubGlobal("fetch", () => Promise.resolve(new Response(body, { status })));
};

afterEach(() => {
  vi.unstubAllGlobals();
});

test("gives the reply in the expected shape", async () => {
  replyWith('{"name":"lantern"}');

  const reply = await read("/v1/acts", shape);

  expect(reply).toEqual({ name: "lantern" });
});

test("says that the agent cannot be reached", async () => {
  vi.stubGlobal("fetch", () => Promise.reject(new TypeError("Failed to fetch")));

  const reply = read("/v1/acts", shape);

  await expect(reply).rejects.toMatchObject({ failure: { kind: "unreachable" } });
});

test("keeps the code of a refusal", async () => {
  replyWith(JSON.stringify(refusalReply("AGL-REG-0004")), 500);

  const reply = read("/v1/acts", shape);

  await expect(reply).rejects.toMatchObject({
    failure: { kind: "refused", code: "AGL-REG-0004", runId: null },
  });
});

test("keeps the ID of a run that failed", async () => {
  replyWith(JSON.stringify(refusalReply("AGL-REG-0002", "run-1")), 503);

  const reply = read("/v1/acts", shape);

  await expect(reply).rejects.toMatchObject({ failure: { code: "AGL-REG-0002", runId: "run-1" } });
});

test("knows no code when a refusal is not the agent's own", async () => {
  replyWith("<h1>Bad gateway</h1>", 502);

  const reply = read("/v1/acts", shape);

  await expect(reply).rejects.toMatchObject({
    failure: { kind: "refused", code: null, runId: null },
  });
});

test.each(['{"title":"lantern"}', "not JSON"])("does not understand %s", async (body) => {
  replyWith(body);

  const reply = read("/v1/acts", shape);

  await expect(reply).rejects.toMatchObject({ failure: { kind: "notUnderstood" } });
});
