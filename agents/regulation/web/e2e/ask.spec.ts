import { expect, type Page, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { startAgent } from "./ownAgent";
import { breakModel, modelCallsAbout, scriptModel, type ToolCall } from "./scriptedModel";
import { strictQuestion, strictRefusal } from "./strictShapes";

const CLAIM = "A keeper tests each paper lantern before its sale.";
const READ: ToolCall = { name: "read_provision", input: { address: "lantern:3(1)(a)" } };
const ANSWER: ToolCall = {
  name: "final_answer",
  input: { claims: [{ text: CLAIM, citations: ["lantern:3(1)(a)"] }] },
};

const questionsSentBy = (page: Page): string[] => {
  const sent: string[] = [];
  page.on("request", (request) => {
    if (request.url().endsWith("/v1/questions")) {
      sent.push(request.method());
    }
  });
  return sent;
};

test("answers one question for one click, beside the law it cites", async ({ page, request }, {
  project,
}) => {
  const question = `What does a keeper do before the sale, asked in ${project.name}?`;
  await scriptModel(request, question, [READ, ANSWER], { firstReplyAfter: 1500 });
  const sent = questionsSentBy(page);
  await page.goto("/");
  const ask = page.getByRole("region", { name: "Ask a question" });
  await ask.getByRole("textbox").fill(question);
  const reply = page.waitForResponse("/v1/questions");

  await ask.getByRole("button", { name: "Ask" }).dblclick();

  await expect(ask.getByRole("timer")).toBeVisible();
  await ask.getByRole("button", { name: "Ask" }).click({ force: true });
  await expectAccessible(page);
  const run = strictQuestion.parse(await (await reply).json());
  const claims = ask.getByRole("list", { name: "Claims" });
  await expect(claims.getByText(CLAIM)).toBeVisible();
  await expect(claims.getByText("Lantern Regulation Art. 3(1)(a)")).toBeVisible();
  await expect(claims.getByText("test each paper lantern before its sale;")).toBeVisible();
  await expect(ask.getByText("31 January 2026")).toBeVisible();
  await expect(ask.getByText("This is not legal advice.")).toBeVisible();
  await expect(ask.getByText(run.runId)).toBeVisible();
  await expect(ask.getByRole("textbox")).toHaveValue(question);
  await expectAccessible(page);

  await page.reload();
  await expect(page.getByText("1 act held")).toBeVisible();

  await expect(ask.getByRole("textbox")).toHaveValue("");
  expect(sent).toEqual(["POST"]);
  expect(await modelCallsAbout(request, question)).toMatchObject({ count: 2 });
});

test("asks about a chosen act with the keyboard alone", async ({ page, request }, { project }) => {
  const question = `Which duty has a keeper, typed in ${project.name}?`;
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
  expect(strictQuestion.parse(await answered.json()).outcome).toBe("ANSWERED");
  await expect(ask.getByRole("status")).toHaveText("Answered, with 1 claim.");
});

test("leaves no question and no answer behind", async ({ page, request }, { project }) => {
  const question = `Which secret does a keeper keep, asked in ${project.name}?`;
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

test("sends nothing again when no model answers", async ({ page, request }, { project }) => {
  test.setTimeout(120_000);
  const question = `What if no model answers in ${project.name}?`;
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
  expect(strictRefusal.parse(await refused.json()).code).toBe("AGL-REG-0002");
  await expect(ask.getByRole("alert")).toContainText("AGL-REG-0002");
  await expect(ask.getByRole("textbox")).toHaveValue(question);
  await expectAccessible(page);
  await page.reload();
  await expect(page.getByText("1 act held")).toBeVisible();
  expect(sent).toEqual(["POST"]);
});
