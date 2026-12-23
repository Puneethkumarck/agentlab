import { delay, http, HttpResponse } from "msw";
import { expect, test } from "vitest";

import { actsReply, lanternAct } from "../test/actsReply";
import { agent } from "../test/agent";
import { expectAccessible } from "../test/expectAccessible";
import { renderPage } from "../test/renderPage";

const ACTS = "/v1/acts";

test("lists each act with its version and origin, and the notice", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply())));

  const page = await renderPage();

  const lantern = page.getByRole("listitem").filter({ hasText: "Lantern Regulation" });
  await expect.element(lantern.getByRole("heading", { name: "Regulation on lanterns" })).toBeVisible();
  await expect.element(lantern).toHaveTextContent("9 January 2024");
  await expect.element(lantern).toHaveTextContent("1,234");
  await expect.element(lantern).toHaveTextContent("CC BY 4.0");
  await expect
    .element(lantern.getByRole("link", { name: "Official text of Lantern Regulation" }))
    .toHaveAttribute("href", "https://example.org/lantern");
  await expect.element(page.getByText("Only the official text counts.")).toBeVisible();
  await expect.element(page.getByText("2 acts held")).toBeVisible();
  await expectAccessible(page);
});

test("keeps the agent's order", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply())));

  const page = await renderPage();

  await expect.element(page.getByRole("listitem").nth(0)).toHaveTextContent("Regulation on lanterns");
  await expect.element(page.getByRole("listitem").nth(1)).toHaveTextContent("Bell Act");
});

test("shows marks in a title as text, and an unsafe origin without a link", async () => {
  const act = lanternAct({ title: "On <b>lanterns</b>", origin: "javascript:alert(1)" });
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([act]))));

  const page = await renderPage();

  await expect.element(page.getByRole("heading", { name: "On <b>lanterns</b>" })).toBeVisible();
  await expect.element(page.getByText("javascript:alert(1)")).toBeVisible();
  await expect.element(page.getByRole("link")).not.toBeInTheDocument();
});

test("says that the acts are being loaded", async () => {
  agent.use(
    http.get(ACTS, async () => {
      await delay("infinite");
    }),
  );

  const page = await renderPage();

  await expect.element(page.getByRole("status")).toHaveTextContent("Loading the acts");
  await expectAccessible(page);
});

test("says that the agent cannot be reached", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.error()));

  const page = await renderPage();

  await expect.element(page.getByRole("alert")).toHaveTextContent("The agent cannot be reached");
  await expect.element(page.getByRole("alert")).toHaveTextContent("Check that it is running");
  await expectAccessible(page);
});

test("shows the code when the agent refuses", async () => {
  agent.use(
    http.get(ACTS, () =>
      HttpResponse.json(
        { code: "AGL-REG-0004", status: "Internal Server Error", message: "x", details: null },
        { status: 500 },
      ),
    ),
  );

  const page = await renderPage();

  await expect.element(page.getByRole("alert")).toHaveTextContent("The acts could not be loaded");
  await expect.element(page.getByRole("alert")).toHaveTextContent("AGL-REG-0004");
  await expectAccessible(page);
});

test("shows no part of a reply it does not understand", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json({ acts: [{ title: "Half an act" }] })));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent("The page did not understand the agent");
  await expect.element(page.getByText("Half an act")).not.toBeInTheDocument();
  await expectAccessible(page);
});
