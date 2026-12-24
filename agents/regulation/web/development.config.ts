import { mergeConfig } from "vite";

import page from "./vite.config";

// A file of its own, because Vitest reads vite.config.ts: a test must find no way to an agent.
export default mergeConfig(page, {
  server: { proxy: { "/v1": process.env["AGENT_URL"] ?? "http://localhost:8083" } },
});
