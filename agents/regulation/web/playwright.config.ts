import { defineConfig } from "@playwright/test";

// Gradle's webBrowserTest sets it: the launcher PageAgent, started without any provider key.
const command =
  process.env["PAGE_AGENT_COMMAND"] ??
  "echo 'Run the browser tests with ./gradlew :agents:regulation:webBrowserTest' >&2; exit 1";

export default defineConfig({
  testDir: "e2e",
  outputDir: "../build/web/browser-test",
  forbidOnly: true,
  retries: 0,
  reporter: "list",
  use: {
    baseURL: process.env["AGENT_URL"],
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
  projects: [
    { name: "light", use: { colorScheme: "light" } },
    // The layout does not depend on the colours, and an agent with the real acts starts slowly.
    { name: "dark", use: { colorScheme: "dark" }, testIgnore: "realActs.spec.ts" },
  ],
  webServer: {
    command,
    cwd: "..",
    // The named groups become AGENT_URL, MODEL_URL and AGENTS_URL in the tests.
    wait: {
      stdout:
        /PAGE AGENT (?<agent_url>\S+) MODEL (?<model_url>\S+) AGENTS (?<agents_url>\S+) READY/,
    },
    stdout: "pipe",
    timeout: 180_000,
    gracefulShutdown: { signal: "SIGTERM", timeout: 30_000 },
  },
});
