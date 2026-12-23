import { defineConfig } from "@playwright/test";

// Gradle's webBrowserTest sets it: the launcher PageAgent, started without any provider key.
const command = process.env["PAGE_AGENT_COMMAND"];
if (command === undefined) {
  throw new Error("Run the browser tests with ./gradlew :agents:regulation:webBrowserTest");
}

export default defineConfig({
  testDir: "e2e",
  outputDir: "../build/web/browser-test",
  forbidOnly: true,
  retries: 0,
  reporter: "list",
  use: { baseURL: process.env["AGENT_URL"], trace: "retain-on-failure" },
  projects: [
    { name: "light", use: { colorScheme: "light" } },
    { name: "dark", use: { colorScheme: "dark" } },
  ],
  webServer: {
    command,
    cwd: "..",
    // The named group becomes AGENT_URL in the tests.
    wait: { stdout: /PAGE AGENT (?<agent_url>\S+) READY/ },
    stdout: "pipe",
    timeout: 180_000,
    gracefulShutdown: { signal: "SIGTERM", timeout: 30_000 },
  },
});
