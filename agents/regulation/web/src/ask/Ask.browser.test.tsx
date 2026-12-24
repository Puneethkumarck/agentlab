import { delay, http, HttpResponse } from "msw";
import { beforeEach, expect, test, vi } from "vitest";
import { type Locator, userEvent } from "vitest/browser";

import { actsReply } from "../test/actsReply";
import { agent } from "../test/agent";
import { expectAccessible } from "../test/expectAccessible";
import { loseInternet } from "../test/loseInternet";
import { answeredReply, claim, endedReply, RUN_ID } from "../test/runReply";
import { lawsNotStored, refusalReply } from "../test/refusalReply";
import { renderAsk } from "../test/renderPage";

const QUESTIONS = "/v1/questions";
const WAITING = "The laws are still being loaded. The page tries again by itself every second.";

beforeEach(() => {
  agent.use(http.get("/v1/acts", () => HttpResponse.json(actsReply())));
});

/** Prepares the replies in turn, the last one for good, and keeps the questions that arrive. */
const answerWith = (...replies: (() => Response | Promise<Response>)[]): unknown[] => {
  const sent: unknown[] = [];
  agent.use(
    http.post(QUESTIONS, async ({ request }) => {
      sent.push(await request.json());
      const reply = replies[Math.min(sent.length, replies.length) - 1];
      return reply === undefined ? HttpResponse.error() : reply();
    }),
  );
  return sent;
};

const answered = () => HttpResponse.json(answeredReply());

/** What a browser tells the page when its tab is shown again. */
const returnToTheTab = async () => {
  window.dispatchEvent(new Event("visibilitychange"));
  window.dispatchEvent(new Event("focus"));
  window.dispatchEvent(new Event("online"));
  // Whatever these set off would have left before this reply is back.
  await fetch("/v1/acts");
};

test("shows each claim beside every provision it cites, the acts, the notice and the run", async () => {
  answerWith(answered);
  const { page, ask, question, button } = await renderAsk();
  await question.fill("What does a keeper do?");

  await button.click();

  await expect.element(ask.getByRole("status")).toHaveTextContent("Answered, with 2 claims.");
  const claims = ask.getByRole("list", { name: "Claims" });
  const first = claims.getByRole("listitem").filter({ hasText: "A keeper tests" });
  await expect
    .element(first.getByText("A keeper tests each paper lantern before its sale."))
    .toBeVisible();
  await expect.element(first.getByText("Lantern Regulation Art. 3(1)(a)")).toBeVisible();
  await expect.element(first.getByText("test each paper lantern before its sale;")).toBeVisible();
  await expect.element(first.getByText("Lantern Regulation Art. 4(1)")).toBeVisible();
  await expect
    .element(first.getByText("A keeper that infringes Article 3(1) shall pay a fine."))
    .toBeVisible();
  await expect.element(claims.getByText("The fine for a bell is EUR 100.")).toBeVisible();
  await expect.element(first.getByText("Jurisdiction: Lantern Islands")).toBeVisible();
  await expect
    .element(claims.getByText("Jurisdictions: Bell Republic, Lantern Islands"))
    .toBeVisible();
  const acts = ask.getByRole("list", { name: "Acts cited" });
  await expect.element(acts.getByText("31 January 2026")).toBeVisible();
  await expect
    .element(acts.getByRole("link", { name: "Official text of Lantern Regulation" }))
    .toHaveAttribute("href", "https://example.org/lantern");
  await expect.element(acts.getByText(/Lantern Islands/)).toBeVisible();
  await expect
    .element(acts.getByText("Only the official text of the lantern act counts."))
    .toBeVisible();
  await expect
    .element(acts.getByText("Later amendments missing from this text: Act No. 7 of 2026"))
    .toBeVisible();
  await expect.element(ask.getByText("This is not legal advice.")).toBeVisible();
  await expect.element(ask.getByText(RUN_ID)).toBeVisible();
  await expect.element(question).toHaveValue("What does a keeper do?");
  await expectAccessible(page);
});

test("says that a question costs money", async () => {
  const { page, ask } = await renderAsk();

  await expect
    .element(ask.getByText("Each question costs money: the agent asks a paid model."))
    .toBeVisible();
  await expectAccessible(page);
});

test("keeps the question beside its answer when the box changes", async () => {
  answerWith(answered);
  const { ask, question, button } = await renderAsk();
  await question.fill("What does a keeper do?");
  await button.click();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();

  await question.fill("Something else");

  await expect.element(ask.getByText("What does a keeper do?")).toBeVisible();
});

test("shows marks as text, and an unsafe origin without a link", async () => {
  const marked = claim({
    text: "Ring <b>twice</b>",
    citations: [{ address: "bell:9", pinpoint: "Bell <i>Act</i>", text: "<script>x</script>" }],
    jurisdictions: ["Bell <u>Republic</u>"],
  });
  const act = {
    key: "bell",
    shortName: "Bell Act",
    version: "2024-01-09",
    origin: "javascript:alert(1)",
    jurisdiction: "Bell <u>Republic</u>",
    notice: "As <b>adopted</b>",
    missingAmendments: [],
  };
  answerWith(() => HttpResponse.json(answeredReply({ claims: [marked], acts: [act] })));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect.element(ask.getByRole("status")).toHaveTextContent("Answered, with 1 claim.");
  await expect.element(ask.getByText("Ring <b>twice</b>")).toBeVisible();
  await expect.element(ask.getByText("Bell <i>Act</i>")).toBeVisible();
  await expect.element(ask.getByText("<script>x</script>")).toBeVisible();
  await expect.element(ask.getByText("Jurisdiction: Bell <u>Republic</u>")).toBeVisible();
  await expect.element(ask.getByText("As <b>adopted</b>")).toBeVisible();
  await expect.element(ask.getByText("javascript:alert(1)")).toBeVisible();
  await expect.element(ask.getByRole("link")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("asks about all acts when none is chosen", async () => {
  const sent = answerWith(answered);
  const { ask, question, button } = await renderAsk();
  await question.fill("  What does a keeper do?  ");

  await button.click();

  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toEqual([{ question: "What does a keeper do?", acts: [] }]);
});

test("asks about the chosen acts, with the keyboard alone", async () => {
  const sent = answerWith(answered);
  const { ask } = await renderAsk();
  await expect.element(ask.getByRole("checkbox", { name: "Bell Act" })).toBeVisible();

  await userEvent.keyboard("{Tab}Bells?{Tab}{Tab}[Space]{Tab}{Enter}");

  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toEqual([{ question: "Bells?", acts: ["bell"] }]);
});

test("shows that the agent is working, and lets the time go on", async () => {
  answerWith(async () => {
    await delay("infinite");
    return answered();
  });
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect
    .element(ask.getByRole("status"))
    .toHaveTextContent(
      "The agent is working on your question. This usually takes some seconds, and at most two minutes.",
    );
  await expect.element(ask.getByText("Closing the page may not stop the cost.")).toBeVisible();
  await expect.element(ask.getByRole("timer")).toHaveTextContent("0:00");
  await expect.element(ask.getByRole("timer"), { timeout: 4000 }).toHaveTextContent("0:02");
  await expectAccessible(page);
});

test.each<[string, (button: Locator) => Promise<void>]>([
  ["a double click", (button) => button.dblClick()],
  [
    "another click",
    async (button) => {
      await button.click();
      await button.click({ force: true });
    },
  ],
  [
    "Enter on the button",
    async (button) => {
      await button.click();
      await userEvent.keyboard("{Enter}");
    },
  ],
])("sends one question for %s", async (_what, press) => {
  const running = Promise.withResolvers<undefined>();
  const sent = answerWith(async () => {
    await running.promise;
    return answered();
  });
  const { ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await press(button);

  await expect.element(button).toHaveAttribute("aria-disabled", "true");
  await expect.element(button).toHaveFocus();
  running.resolve(undefined);
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  await expect.element(button).toHaveAttribute("aria-disabled", "false");
  expect(sent).toHaveLength(1);
});

test("sends another question on another click after an answer", async () => {
  const sent = answerWith(answered);
  const { ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  await question.fill("Lanterns?");

  await button.click();

  await expect.element(ask.getByText("Lanterns?", { exact: true }).last()).toBeVisible();
  await expect.poll(() => sent.length).toBe(2);
});

test.each([
  [
    "a refusal",
    () => HttpResponse.json(refusalReply("AGL-REG-0002", RUN_ID), { status: 503 }),
    "No model is available: the usual one and its replacement both failed (AGL-REG-0002). The question may still have cost money. Wait a little, then ask again.",
  ],
  [
    "a lost connection",
    () => HttpResponse.error(),
    "The connection to the agent was lost, or it is not running. The question may still have cost money. Check the agent before you ask again.",
  ],
  [
    "a reply it does not understand",
    () => HttpResponse.json({ outcome: "ANSWERED", answer: "Half" }),
    "The page did not understand the agent, which may have a newer version. The question may still have cost money. Copy it before you reload the page: that empties the box.",
  ],
])("sends nothing again after %s, and keeps the question", async (_what, reply, message) => {
  const sent = answerWith(reply);
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("alert")).toHaveTextContent(message);

  await returnToTheTab();

  expect(sent).toHaveLength(1);
  await expect.element(ask.getByRole("alert")).toBeVisible();
  await expect.element(question).toHaveValue("Bells?");
  await expect.element(button).toHaveAttribute("aria-disabled", "false");
  await expectAccessible(page);
});

test("sends nothing again when the person returns to the tab while it runs", async () => {
  const running = Promise.withResolvers<undefined>();
  const sent = answerWith(async () => {
    await running.promise;
    return answered();
  });
  const { ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("timer")).toBeVisible();
  loseInternet();

  await returnToTheTab();

  running.resolve(undefined);
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toHaveLength(1);
});

const LIST_OF_CODES =
  "https://github.com/Puneethkumarck/agentlab/blob/main/agents/regulation/ERRORS.md";

test("says why a run ended without an answer, and links the code", async () => {
  answerWith(() => HttpResponse.json(endedReply("TIMEOUT", "AGL-REG-0008")));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  const status = ask.getByRole("status");
  await expect
    .element(status)
    .toHaveTextContent(
      "The agent ran out of time (AGL-REG-0008). Ask again, or ask about less at once.",
    );
  const link = status.getByRole("link", { name: "AGL-REG-0008, explained in a new tab" });
  await expect.element(link).toHaveAttribute("href", `${LIST_OF_CODES}#agl-reg-0008`);
  await expect.element(link).toHaveAttribute("target", "_blank");
  await expect.element(link).toHaveAttribute("rel", "noreferrer");
  await expect.element(ask.getByText(RUN_ID)).toBeVisible();
  await expect.element(question).toHaveValue("Bells?");
  await expectAccessible(page);
});

test("names the missing part and the outside act, and says what to do", async () => {
  const missing = { missingPart: "the <b>fee</b>", outsideAct: "Bell Act <i>1999</i>" };
  answerWith(() => HttpResponse.json(endedReply("NOT_FOUND", "AGL-REG-0005", missing)));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect
    .element(ask.getByRole("status"))
    .toHaveTextContent(
      "The laws held here do not answer the whole question (AGL-REG-0005). Ask again without the missing part, or look for that part elsewhere. What is missing: the <b>fee</b> A law that is not held here may say it: Bell Act <i>1999</i>",
    );
  await expectAccessible(page);
});

test("shows an unknown code, and links no code of the model's own words", async () => {
  const missing = { missingPart: "the fee, see AGL-REG-0102" };
  answerWith(() => HttpResponse.json(endedReply("LOST", "NEW-1", missing)));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect
    .element(ask.getByRole("status"))
    .toHaveTextContent(
      "The agent ended without an answer (NEW-1). Ask again, or put the question another way. What is missing: the fee, see AGL-REG-0102",
    );
  await expect.element(ask.getByRole("link")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("shows the general sentence when a question fails with an unknown code", async () => {
  answerWith(() => HttpResponse.json(refusalReply("AGL-REG-9999"), { status: 500 }));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect
    .element(ask.getByRole("alert"))
    .toHaveTextContent(
      "The question failed (AGL-REG-9999). It may still have cost money. To try again, ask again.",
    );
  await expectAccessible(page);
});

test("shows the run's ID when both models failed", async () => {
  answerWith(() => HttpResponse.json(refusalReply("AGL-REG-0002", RUN_ID), { status: 503 }));
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect.element(ask.getByText(RUN_ID)).toBeVisible();
  await expect
    .element(ask.getByRole("alert").getByRole("link", { name: /AGL-REG-0002/ }))
    .toBeVisible();
  await expectAccessible(page);
});

test("waits for the laws, then shows that the agent is working", async () => {
  const running = Promise.withResolvers<undefined>();
  const sent = answerWith(lawsNotStored, async () => {
    await running.promise;
    return answered();
  });
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");

  await button.click();

  await expect.element(ask.getByRole("status")).toHaveTextContent(WAITING);
  await expect.element(ask.getByRole("timer")).not.toBeInTheDocument();
  await expectAccessible(page);
  await expect.element(ask.getByRole("timer"), { timeout: 4000 }).toBeVisible();
  running.resolve(undefined);
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toHaveLength(2);
});

test("announces no work while the agent goes on refusing", async () => {
  const sent = answerWith(lawsNotStored, lawsNotStored, lawsNotStored, answered);
  const { ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("status")).toHaveTextContent(WAITING);
  const announced: (string | null)[] = [];
  const watcher = new MutationObserver(() => {
    announced.push(ask.getByRole("status").element().textContent);
  });
  watcher.observe(ask.element(), { childList: true, characterData: true, subtree: true });

  await expect.poll(() => sent.length, { timeout: 5000 }).toBe(3);

  watcher.disconnect();
  expect(announced).toEqual([]);
  // A question left waiting would be sent into the next test.
  await expect.element(ask.getByRole("list", { name: "Claims" }), { timeout: 4000 }).toBeVisible();
});

test("does not leave the question waiting for the person to return to the tab", async () => {
  const sent = answerWith(lawsNotStored, answered);
  const { ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  vi.spyOn(document, "visibilityState", "get").mockReturnValue("hidden");

  await button.click();

  await expect
    .element(ask.getByRole("list", { name: "Claims" }), { timeout: 4000 })
    .toBeInTheDocument();
  expect(sent).toHaveLength(2);
});

test("sends no blank question, says what to change and keeps the answer", async () => {
  const sent = answerWith(answered);
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  await question.fill("  ");

  await button.click();

  await expect.element(ask.getByRole("alert")).toHaveTextContent("Type a question.");
  await expect.element(question).toHaveFocus();
  await expect.element(question).toBeInvalid();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toHaveLength(1);
  await expectAccessible(page);
});

test.each([
  [1799, ""],
  [1800, "200 characters left"],
  [1999, "1 character left"],
  [2000, "0 characters left"],
  [2003, "3 characters too many"],
])("tells of the room left after %d characters: %j", async (typed, told) => {
  const { page, question } = await renderAsk();

  await question.fill("a".repeat(typed));

  await expect.element(question).toHaveAccessibleDescription(told);
  await expectAccessible(page);
});

test("sends no question past the limit, says what to change and keeps the answer", async () => {
  const sent = answerWith(answered);
  const { page, ask, question, button } = await renderAsk();
  await question.fill("Bells?");
  await button.click();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  await question.fill("a".repeat(2001));

  await button.click();

  await expect.element(ask.getByRole("alert")).toHaveTextContent("Use at most 2,000 characters.");
  await expect.element(question).toHaveFocus();
  await expect.element(ask.getByRole("list", { name: "Claims" })).toBeVisible();
  expect(sent).toHaveLength(1);
  await expectAccessible(page);
});
