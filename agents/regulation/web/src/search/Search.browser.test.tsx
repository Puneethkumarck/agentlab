import { delay, http, HttpResponse } from "msw";
import { beforeEach, expect, test } from "vitest";
import { userEvent } from "vitest/browser";

import { actsReply } from "../test/actsReply";
import { agent } from "../test/agent";
import { expectAccessible } from "../test/expectAccessible";
import { loseInternet } from "../test/loseInternet";
import { lawsNotStored, refusalReply } from "../test/refusalReply";
import { renderSearch } from "../test/renderPage";
import { foundProvision, searchReply } from "../test/searchReply";

const SEARCHES = "/v1/searches";
const PAST_THE_QUESTION = "{Tab}{Tab}{Tab}{Tab}";
const LOADING = "The laws are still being loaded. The page tries again by itself every second.";

beforeEach(() => {
  agent.use(http.get("/v1/acts", () => HttpResponse.json(actsReply())));
});

test("lists the provisions in the agent's order and announces their number", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json(searchReply())));
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale of lanterns");

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent("2 provisions found");
  const found = search.getByRole("listitem");
  await expect
    .element(found.nth(0).getByRole("heading", { level: 3 }))
    .toHaveTextContent("Article 3(1), point (a), Lantern Regulation");
  await expect.element(found.nth(0).getByText("Lantern Islands")).toBeVisible();
  await expect.element(found.nth(0).getByText("Duties of keepers")).toBeVisible();
  await expect
    .element(found.nth(0).getByText("test each paper lantern before its sale;"))
    .toBeVisible();
  await expect
    .element(found.nth(1).getByRole("heading", { level: 3 }))
    .toHaveTextContent("Article 1, Lantern Regulation");
  await expect.element(found.nth(1).getByText("Bell Republic")).toBeVisible();
  await expectAccessible(page);
});

test("says that a search costs nothing", async () => {
  const { page, search } = await renderSearch();

  await expect
    .element(search.getByText("A search asks no model, so it costs nothing."))
    .toBeVisible();
  await expectAccessible(page);
});

test("shows marks in a provision as text", async () => {
  const marked = foundProvision({
    pinpoint: "Article <i>9</i>",
    articleTitle: "On <b>bells</b>",
    text: "ring <script>alert(1)</script> twice",
  });
  agent.use(http.post(SEARCHES, () => HttpResponse.json(searchReply([marked]))));
  const { page, search, words, button } = await renderSearch();
  await words.fill("bells");

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent("1 provision found");
  await expect.element(search.getByRole("heading", { name: "Article <i>9</i>" })).toBeVisible();
  await expect.element(search.getByText("On <b>bells</b>")).toBeVisible();
  await expect.element(search.getByText("ring <script>alert(1)</script> twice")).toBeVisible();
  await expectAccessible(page);
});

test("searches all acts when none is chosen", async () => {
  const sent: unknown[] = [];
  agent.use(
    http.post(SEARCHES, async ({ request }) => {
      sent.push(await request.json());
      return HttpResponse.json(searchReply());
    }),
  );
  const { search, words, button } = await renderSearch();
  await words.fill("  sale  ");

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent("2 provisions found");
  expect(sent).toEqual([{ words: "sale", acts: [] }]);
});

test("searches the chosen acts, with the keyboard alone", async () => {
  const sent: unknown[] = [];
  agent.use(
    http.post(SEARCHES, async ({ request }) => {
      sent.push(await request.json());
      return HttpResponse.json(searchReply());
    }),
  );
  const { page, search, words } = await renderSearch();
  await expect.element(search.getByRole("checkbox", { name: "Bell Act" })).toBeVisible();

  await userEvent.keyboard(`${PAST_THE_QUESTION}{Tab}sale{Tab}{Tab}[Space]{Tab}{Enter}`);

  await expect.element(search.getByRole("status")).toHaveTextContent("2 provisions found");
  expect(sent).toEqual([{ words: "sale", acts: ["bell"] }]);
  await expect.element(words).toHaveValue("sale");
  await expectAccessible(page);
});

test("sends no blank words and says what to change", async () => {
  const { page, search, words, button } = await renderSearch();

  await button.click();

  await expect
    .element(search.getByRole("alert"))
    .toHaveTextContent("Type some words to search for.");
  await expect.element(words).toHaveFocus();
  await expect.element(words).toHaveAccessibleDescription("Type some words to search for.");
  await expect.element(words).toBeInvalid();
  await expectAccessible(page);
});

test("sends no words that are too long, and drops the message once they are short", async () => {
  const { page, search, words, button } = await renderSearch();
  await words.fill("a".repeat(401));
  await button.click();
  await expect.element(search.getByRole("alert")).toHaveTextContent("Use at most 400 characters.");
  await expectAccessible(page);

  await words.fill("a");

  await expect.element(search.getByRole("alert")).not.toBeInTheDocument();
  await expect.element(words).toBeValid();
});

test("says that it searches", async () => {
  agent.use(
    http.post(SEARCHES, async () => {
      await delay("infinite");
    }),
  );
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent("Searching…");
  await expectAccessible(page);
});

test("says that nothing was found", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json(searchReply([]))));
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect
    .element(search.getByRole("status"))
    .toHaveTextContent("No provision found. Try other words, or more acts.");
  await expect.element(search.getByRole("list")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test.each([
  [
    "AGL-REG-0003",
    400,
    "The agent cannot read this search (AGL-REG-0003). Use fewer or shorter words, or fewer acts, then search again.",
  ],
  [
    "AGL-REG-0200",
    400,
    "The agent no longer holds an act you chose (AGL-REG-0200). Reload the page to see the acts it holds.",
  ],
  ["AGL-REG-0004", 500, "The search failed (AGL-REG-0004). To try again, search again."],
])("explains the refusal %s", async (code, status, message) => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json(refusalReply(code), { status })));
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect.element(search.getByRole("alert")).toHaveTextContent(message);
  await expect.element(search.getByRole("alert").getByRole("link")).toHaveTextContent(code);
  await expectAccessible(page);
});

test("says that the agent cannot be reached", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.error()));
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect
    .element(search.getByRole("alert"))
    .toHaveTextContent("The agent cannot be reached. Check that it is running, then search again.");
  await expectAccessible(page);
});

test("shows the newer search only", async () => {
  const older = Promise.withResolvers<undefined>();
  const olderAnswered = Promise.withResolvers<undefined>();
  agent.use(
    http.post(SEARCHES, async ({ request }) => {
      const isOlder = JSON.stringify(await request.json()).includes("older");
      if (isOlder) {
        await older.promise;
        olderAnswered.resolve(undefined);
      }
      const articleTitle = isOlder ? "Older" : "Newer";
      return HttpResponse.json(searchReply([foundProvision({ articleTitle })]));
    }),
  );
  const { search, words, button } = await renderSearch();
  await words.fill("older");
  await button.click();
  await words.fill("newer");

  await button.click();

  await expect.element(search.getByText("Newer")).toBeVisible();
  older.resolve(undefined);
  await olderAnswered.promise;
  await expect.element(search.getByText("Newer")).toBeVisible();
  await expect.element(search.getByText("Older")).not.toBeInTheDocument();
});

test("stops trying an older search once there is a newer one", async () => {
  const sent: string[] = [];
  agent.use(
    http.post(SEARCHES, async ({ request }) => {
      sent.push(JSON.stringify(await request.json()).includes("older") ? "older" : "newer");
      return sent.length < 4 ? lawsNotStored() : HttpResponse.json(searchReply());
    }),
  );
  const { search, words, button } = await renderSearch();
  await words.fill("older");
  await button.click();
  await expect.element(search.getByRole("status")).toHaveTextContent(LOADING);
  await words.fill("newer");

  await button.click();

  await expect
    .element(search.getByRole("status"), { timeout: 8000 })
    .toHaveTextContent("2 provisions found");
  expect(sent).toEqual(["older", "newer", "newer", "newer"]);
});

test("searches on a machine without internet", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json(searchReply())));
  const { search, words, button } = await renderSearch();
  await words.fill("sale");
  loseInternet();

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent("2 provisions found");
});

test("shows no part of a reply it does not understand", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json({ results: [{ text: "Half" }] })));
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect
    .element(search.getByRole("alert"))
    .toHaveTextContent(
      "The page did not understand the agent. Reload the page, in case the agent has a newer version.",
    );
  await expect.element(search.getByText("Half")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("takes away what it found when the next words are refused", async () => {
  agent.use(http.post(SEARCHES, () => HttpResponse.json(searchReply())));
  const { search, words, button } = await renderSearch();
  await words.fill("sale");
  await button.click();
  await expect.element(search.getByRole("status")).toHaveTextContent("2 provisions found");
  await words.fill("");

  await button.click();

  await expect
    .element(search.getByRole("alert"))
    .toHaveTextContent("Type some words to search for.");
  await expect.element(search.getByRole("list")).not.toBeInTheDocument();
  await expect.element(search.getByRole("status")).toHaveTextContent("");
});

test("does not complain about words that are still being typed", async () => {
  const { search, words, button } = await renderSearch();
  await button.click();
  await expect.element(search.getByRole("alert")).toBeVisible();
  await words.fill("sale");

  await words.fill("");

  await expect.element(search.getByRole("alert")).not.toBeInTheDocument();
});

test("waits while the laws are being loaded, then shows what it found", async () => {
  const tries: number[] = [];
  agent.use(
    http.post(SEARCHES, () => {
      tries.push(performance.now());
      return tries.length < 3 ? lawsNotStored() : HttpResponse.json(searchReply());
    }),
  );
  const { page, search, words, button } = await renderSearch();
  await words.fill("sale");

  await button.click();

  await expect.element(search.getByRole("status")).toHaveTextContent(LOADING);
  await expectAccessible(page);
  await expect
    .element(search.getByRole("status"), { timeout: 5000 })
    .toHaveTextContent("2 provisions found");
  expect(tries).toHaveLength(3);
  expect((tries[1] ?? 0) - (tries[0] ?? 0)).toBeGreaterThanOrEqual(990);
});
