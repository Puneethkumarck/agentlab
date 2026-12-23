import { expect, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { startAgent } from "./ownAgent";
import { ANSWER, CLAIM, modelCallsAbout, questionFor, READ, scriptModel } from "./scriptedModel";
import { strictActs, strictRefusal, strictRun, strictSearch } from "./strictShapes";

test("waits for an agent that is still storing its laws, then goes on without a click", async ({
  page,
  request,
}, { project }) => {
  test.setTimeout(240_000);
  const question = questionFor(project.name, "What does a keeper do so early?");
  await scriptModel(request, question, [READ, ANSWER]);
  const agent = await startAgent(request, "held");
  const refusal = page.waitForResponse("**/v1/acts");
  await page.goto(agent.url);
  const refused = await refusal;
  expect(refused.status()).toBe(503);
  expect(refused.headers()["retry-after"]).toBe("5");
  expect(strictRefusal.parse(await refused.json()).code).toBe("AGL-REG-0203");
  const search = page.getByRole("region", { name: "Search the provisions" });
  await search.getByRole("searchbox").fill("test before the sale");
  await search.getByRole("button", { name: "Search" }).click();
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  await ask.getByRole("button", { name: "Ask" }).click();
  const waiting =
    "The laws are still being loaded. The page tries again by itself every 5 seconds.";
  await expect(page.getByRole("region", { name: "Acts" }).getByRole("status")).toHaveText(waiting);
  await expect(search.getByRole("status")).toHaveText(waiting);
  await expect(ask.getByRole("status")).toHaveText(waiting);
  expect(await modelCallsAbout(request, question)).toBe(0);
  await expectAccessible(page);
  const acts = page.waitForResponse((reply) => reply.url().endsWith("/v1/acts") && reply.ok());
  const found = page.waitForResponse((reply) => reply.url().endsWith("/v1/searches") && reply.ok());
  const run = page.waitForResponse((reply) => reply.url().endsWith("/v1/questions") && reply.ok());

  await agent.letGo();

  strictActs.parse(await (await acts).json());
  const { results } = strictSearch.parse(await (await found).json());
  expect(strictRun.parse(await (await run).json()).outcome).toBe("ANSWERED");
  await expect(page.getByText("1 act held")).toBeVisible();
  await expect(ask.getByText(CLAIM)).toBeVisible();
  expect(await modelCallsAbout(request, question)).toBe(2);
  await expect(search.getByRole("heading", { level: 3 })).toHaveText(
    results.map((provision) => provision.pinpoint),
  );
  await expectAccessible(page);
});
