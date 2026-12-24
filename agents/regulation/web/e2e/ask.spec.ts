import { expect, type Page, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { startAgent } from "./ownAgent";
import {
  ANSWER,
  breakModel,
  CLAIM,
  modelCallsAbout,
  questionFor,
  READ,
  scriptModel,
} from "./scriptedModel";
import { strictRun, strictRefusal } from "./strictShapes";

const questionsSentBy = (page: Page): string[] => {
  const sent: string[] = [];
  page.on("request", (request) => {
    if (request.url().endsWith("/v1/questions")) {
      sent.push(request.method());
    }
  });
  return sent;
};

test("answers one question for a double click, beside the law it cites", async ({ page, request }, {
  project,
}) => {
  const question = questionFor(project.name, "What does a keeper do before the sale?");
  await scriptModel(request, question, [READ, ANSWER], { firstReplyAfter: 3000 });
  const sent = questionsSentBy(page);
  await page.goto("/");
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  const reply = page.waitForResponse("/v1/questions");

  await ask.getByRole("button", { name: "Ask" }).dblclick();

  await expect(ask.getByRole("timer")).toBeVisible();
  await expectAccessible(page);
  const run = strictRun.parse(await (await reply).json());
  const claims = ask.getByRole("list", { name: "Claims" });
  await expect(claims.getByText(CLAIM)).toBeVisible();
  await expect(claims.getByText("Lantern Regulation Art. 3(1)(a)")).toBeVisible();
  await expect(claims.getByText("test each paper lantern before its sale;")).toBeVisible();
  await expect(claims.getByText("Jurisdiction: Lantern Islands")).toBeVisible();
  await expect(ask.getByText("31 January 2026")).toBeVisible();
  await expect(ask.getByText(/The lantern text is made up/)).toBeVisible();
  await expect(ask.getByText("This is not legal advice.")).toBeVisible();
  await expect(ask.getByText(run.runId)).toBeVisible();
  await expect(ask.getByRole("textbox")).toHaveValue(question);
  await expectAccessible(page);
  expect(sent).toEqual(["POST"]);
  expect(await modelCallsAbout(request, question)).toBe(2);
});

test("sends nothing again when the page is loaded again", async ({ page, request }, {
  project,
}) => {
  const question = questionFor(project.name, "What does a keeper do after the sale?");
  await scriptModel(request, question, [READ, ANSWER]);
  const sent = questionsSentBy(page);
  await page.goto("/");
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  await ask.getByRole("button", { name: "Ask" }).click();
  await expect(ask.getByText(CLAIM)).toBeVisible();

  await page.reload();

  await expect(page.getByText("1 act held")).toBeVisible();
  await expect(ask.getByRole("textbox")).toHaveValue("");
  expect(sent).toEqual(["POST"]);
  expect(await modelCallsAbout(request, question)).toBe(2);
});

test("asks about a chosen act with the keyboard alone", async ({ page, request }, { project }) => {
  const question = questionFor(project.name, "Which duty has a keeper?");
  await scriptModel(request, question, [READ, ANSWER]);
  await page.goto("/");
  const ask = page.getByRole("region", { name: "Ask a question" });
  await expect(ask.getByRole("checkbox", { name: "Lantern Regulation" })).toBeVisible();
  const reply = page.waitForResponse("/v1/questions");

  await page.keyboard.press("Tab");
  await page.keyboard.type(question);
  await page.keyboard.press("Tab");
  await page.keyboard.press("Space");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");

  const answered = await reply;
  expect(answered.request().postDataJSON()).toEqual({ question, acts: ["lantern"] });
  expect(strictRun.parse(await answered.json()).outcome).toBe("ANSWERED");
  await expect(ask.getByRole("status")).toHaveText("Answered, with 1 claim.");
});

test("leaves no question and no answer behind", async ({ page, request }, { project }) => {
  const question = questionFor(project.name, "Which secret does a keeper keep?");
  await scriptModel(request, question, [READ, ANSWER]);
  const said: string[] = [];
  page.on("console", (message) => said.push(message.text()));
  await page.goto("/");
  const address = page.url();
  const entries = await page.evaluate(() => history.length);
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);

  await ask.getByRole("button", { name: "Ask" }).click();

  await expect(ask.getByText(CLAIM)).toBeVisible();
  expect(page.url()).toBe(address);
  expect(
    await page.evaluate(async () => ({
      entries: history.length,
      state: JSON.stringify(history.state),
      local: localStorage.length,
      session: sessionStorage.length,
      databases: (await indexedDB.databases()).length,
      caches: (await caches.keys()).length,
      cookie: document.cookie,
    })),
  ).toEqual({
    entries,
    state: "null",
    local: 0,
    session: 0,
    databases: 0,
    caches: 0,
    cookie: "",
  });
  expect(said).toEqual([]);
});

test("names the part no law held here answers, and the outside act", async ({ page, request }, {
  project,
}) => {
  const question = questionFor(project.name, "May a keeper pay interest?");
  await scriptModel(request, question, [
    { name: "read_provision", input: { address: "lantern:3(2)" } },
    {
      name: "final_answer",
      input: { notFound: "the rules on interest", outsideAct: "Regulation (EU) 2023/1114" },
    },
  ]);
  await page.goto("/");
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  const reply = page.waitForResponse("/v1/questions");

  await ask.getByRole("button", { name: "Ask" }).click();

  const run = strictRun.parse(await (await reply).json());
  expect(run).toMatchObject({ outcome: "NOT_FOUND", errorCode: "AGL-REG-0005" });
  const status = ask.getByRole("status");
  await expect(status).toContainText("What is missing: the rules on interest");
  await expect(status).toContainText("may say it: Regulation (EU) 2023/1114");
  await expect(status.getByRole("link")).toHaveText("AGL-REG-0005");
  await expect(ask.getByText(run.runId)).toBeVisible();
  await expectAccessible(page);
});

test("sends nothing again after no model answered", async ({ page, request }, { project }) => {
  test.setTimeout(240_000);
  const question = questionFor(project.name, "What if no model answers?");
  await breakModel(request, question);
  const { url } = await startAgent(request, "stored");
  const sent = questionsSentBy(page);
  await page.goto(url);
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  const reply = page.waitForResponse("**/v1/questions");
  await ask.getByRole("button", { name: "Ask" }).click();
  const refused = await reply;
  expect(refused.status()).toBe(503);
  const refusal = strictRefusal.parse(await refused.json());
  expect(refusal.code).toBe("AGL-REG-0002");
  await expect(ask.getByRole("alert")).toContainText("No model is available");
  await expect(ask.getByRole("alert").getByRole("link")).toHaveText("AGL-REG-0002");
  await expect(ask.getByText(refusal.details?.errors?.["runId"]?.[0] ?? "no run")).toBeVisible();
  await expect(ask.getByRole("textbox")).toHaveValue(question);
  await expectAccessible(page);
  const calls = await modelCallsAbout(request, question);

  await page.reload();

  await expect(page.getByText("1 act held")).toBeVisible();
  expect(calls).toBeGreaterThan(0);
  expect(await modelCallsAbout(request, question)).toBe(calls);
  expect(sent).toEqual(["POST"]);
});
