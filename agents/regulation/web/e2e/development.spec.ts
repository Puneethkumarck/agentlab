import { expect, test } from "@playwright/test";
import { createServer } from "vite";

import { ANSWER, CLAIM, modelCallsAbout, questionFor, READ, scriptModel } from "./scriptedModel";
import { strictRun } from "./strictShapes";

test("asks the running agent through the development server", async ({ page, request }, {
  project,
}) => {
  const question = questionFor(project.name, "What does a keeper do while the page is changed?");
  await scriptModel(request, question, [READ, ANSWER]);
  const server = await createServer({
    configFile: "development.config.ts",
    server: { port: 0 },
    logLevel: "error",
    // Both projects run at once, and each server writes to this folder.
    cacheDir: `../build/web/development-${project.name}`,
  });
  try {
    await server.listen();
    await page.goto(server.resolvedUrls?.local[0] ?? "");
    await expect(page.getByText("1 act held")).toBeVisible();
    const asked = page.waitForResponse("**/v1/questions");
    const ask = page.getByRole("region", { name: "Ask a question" });
    await ask.getByRole("textbox").fill(question);

    await ask.getByRole("button").click();

    strictRun.parse(await (await asked).json());
    await expect(ask.getByText(CLAIM)).toBeVisible();
    expect(await modelCallsAbout(request, question)).toBe(2);
  } finally {
    await server.close();
  }
});
