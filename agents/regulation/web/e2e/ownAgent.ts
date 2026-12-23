import { type APIRequestContext, expect } from "@playwright/test";

const LAUNCHER = process.env["AGENTS_URL"] ?? "";

/**
 * Starts an agent for one test alone. A held one waits with storing its laws until let go; a real one
 * holds the real acts instead of the made-up one.
 */
export async function startAgent(
  request: APIRequestContext,
  laws: "stored" | "held" | "real",
): Promise<{ url: string; letGo: () => Promise<void> }> {
  const started = await request.post(`${LAUNCHER}/${laws}`, { timeout: 200_000 });
  expect(started.status()).toBe(201);
  const path = started.headers()["location"] ?? "";
  return {
    url: await started.text(),
    letGo: async () => {
      expect((await request.delete(`${LAUNCHER}${path}`)).status()).toBe(204);
    },
  };
}
