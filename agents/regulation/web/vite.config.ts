import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { playwright } from "@vitest/browser-playwright";
import { msw } from "msw/vite";
import { defineConfig } from "vitest/config";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // Gradle's webDev names the agent; without one, it is the agent of the local stack.
  server: { proxy: { "/v1": process.env["AGENT_URL"] ?? "http://localhost:8083" } },
  build: {
    outDir: "../build/web/dist",
    emptyOutDir: true,
    // The content security policy allows files only, not data addresses.
    assetsInlineLimit: 0,
  },
  test: {
    coverage: {
      provider: "v8",
      include: ["src/**/*.{ts,tsx}"],
      exclude: ["src/main.tsx", "src/test/**", "src/**/*.test.*"],
      reportsDirectory: "../build/reports/web-coverage",
      thresholds: { lines: 80, branches: 70 },
    },
    projects: [
      {
        extends: true,
        test: { name: "unit", environment: "node", include: ["src/**/*.unit.test.ts"] },
      },
      {
        extends: true,
        plugins: [msw({ mode: "worker-only" })],
        // Found late, these would make Vite reload the page in the middle of a test.
        optimizeDeps: { include: ["react-dom/client", "react/jsx-dev-runtime"] },
        test: {
          name: "component",
          include: ["src/**/*.browser.test.tsx"],
          setupFiles: ["src/test/setup.ts"],
          browser: {
            enabled: true,
            headless: true,
            screenshotFailures: false,
            provider: playwright(),
            instances: [
              {
                browser: "chromium",
                name: "light",
                provider: playwright({ contextOptions: { colorScheme: "light" } }),
              },
              {
                browser: "chromium",
                name: "dark",
                provider: playwright({ contextOptions: { colorScheme: "dark" } }),
              },
            ],
          },
        },
      },
    ],
  },
});
