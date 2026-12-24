import { delay, http, HttpResponse } from "msw";
import { expect, test } from "vitest";

import { actsReply, bellAct, chimeAct, lanternAct } from "../test/actsReply";
import { agent } from "../test/agent";
import { expectAccessible } from "../test/expectAccessible";
import { loseInternet } from "../test/loseInternet";
import { lawsNotStored, refusalReply } from "../test/refusalReply";
import { renderPage } from "../test/renderPage";

const ACTS = "/v1/acts";

test("lists each act with its version, origin and notice", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply())));

  const page = await renderPage();

  const lantern = page.getByRole("listitem").filter({ hasText: "Lantern Regulation" }).first();
  await expect
    .element(lantern.getByRole("heading", { name: "Regulation on lanterns" }))
    .toBeVisible();
  await expect.element(lantern.getByText("9 January 2024", { exact: true })).toBeVisible();
  await expect.element(lantern.getByText("02024R0001", { exact: true })).toBeVisible();
  await expect.element(lantern.getByText("1,234", { exact: true })).toBeVisible();
  await expect.element(lantern.getByText("CC BY 4.0", { exact: true })).toBeVisible();
  const origin = lantern.getByRole("link", { name: "Official text of Lantern Regulation" });
  await expect.element(origin).toHaveAttribute("href", "https://example.org/lantern");
  await expect.element(origin).toHaveAttribute("rel", "noreferrer");
  await expect
    .element(lantern.getByText("Only the official text of the lantern act counts."))
    .toBeVisible();
  await expect
    .element(lantern.getByText("Later amendments missing from this text: Act No. 7 of 2026"))
    .toBeVisible();
  const bell = page.getByRole("listitem").filter({ hasText: "Bell Act" });
  await expect.element(bell.getByText("The bell act is shown as adopted.")).toBeVisible();
  await expect.element(bell.getByText(/Later amendments/)).not.toBeInTheDocument();
  await expect.element(page.getByText("2 acts held")).toBeVisible();
  await expectAccessible(page);
});

test("groups the acts by jurisdiction in the agent's order", async () => {
  const lamp = lanternAct({ key: "lamp", title: "Regulation on lamps" });
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([lanternAct(), bellAct, lamp]))));

  const page = await renderPage();

  await expect.element(page.getByText("3 acts held")).toBeVisible();
  const headings = page.getByRole("region", { name: "Acts" }).getByRole("heading").elements();
  expect(headings.map(({ tagName, textContent }) => `${tagName} ${textContent}`)).toEqual([
    "H2 Acts",
    "H3 Lantern Islands",
    "H4 Regulation on lanterns",
    "H4 Regulation on lamps",
    "H3 Bell Republic",
    "H4 Act on bells",
  ]);
  await expectAccessible(page);
});

test("marks an act that is held on this machine only", async () => {
  const lamp = lanternAct({ key: "lamp", title: "Regulation on lamps", local: true });
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([lamp, bellAct]))));

  const page = await renderPage();

  const local = page.getByRole("listitem").filter({ hasText: "Regulation on lamps" });
  await expect.element(local.getByText("Held on this machine only")).toBeVisible();
  const bell = page.getByRole("listitem").filter({ hasText: "Bell Act" });
  await expect.element(bell.getByText("Held on this machine only")).not.toBeInTheDocument();
  await expect
    .element(page.getByRole("heading", { name: "Not present here" }))
    .not.toBeInTheDocument();
  await expectAccessible(page);
});

test("names the acts that are not present here, and does not count or offer them", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([bellAct], [chimeAct]))));

  const page = await renderPage();

  await expect.element(page.getByText("1 act held")).toBeVisible();
  await expect
    .element(page.getByRole("heading", { level: 3, name: "Not present here" }))
    .toBeVisible();
  const chime = page.getByRole("listitem").filter({ hasText: "Charter on wind chimes" });
  await expect.element(chime.getByText("Chime Harbour", { exact: true })).toBeVisible();
  await expect.element(chime.getByText("Personal copy only", { exact: true })).toBeVisible();
  await expect
    .element(chime.getByRole("link", { name: "Official text of Chime Charter" }))
    .toHaveAttribute("href", "https://example.org/chime");
  await expect
    .element(page.getByRole("checkbox", { name: "Chime Charter" }))
    .not.toBeInTheDocument();
  await expectAccessible(page);
});

test("shows marks in a title as text, and an unsafe origin without a link", async () => {
  const act = lanternAct({ title: "On <b>lanterns</b>", origin: "javascript:alert(1)" });
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([act]))));

  const page = await renderPage();

  await expect.element(page.getByRole("heading", { name: "On <b>lanterns</b>" })).toBeVisible();
  await expect.element(page.getByText("javascript:alert(1)")).toBeVisible();
  await expect.element(page.getByRole("link")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("says that the acts are being loaded", async () => {
  agent.use(
    http.get(ACTS, async () => {
      await delay("infinite");
    }),
  );

  const page = await renderPage();

  await expect
    .element(page.getByRole("region", { name: "Acts" }).getByRole("status"))
    .toHaveTextContent("Loading the acts…");
  await expectAccessible(page);
});

test("says that the agent cannot be reached", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.error()));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent(
      "The agent cannot be reached. Check that it is running, then reload the page.",
    );
  await expectAccessible(page);
});

test("shows the code when the agent refuses", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(refusalReply("AGL-REG-0004"), { status: 500 })));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent(
      "The acts could not be loaded (AGL-REG-0004). To try again, reload the page.",
    );
  await expect.element(page.getByRole("alert").getByRole("link")).toHaveTextContent("AGL-REG-0004");
  await expectAccessible(page);
});

test("shows no part of a reply it does not understand", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json({ acts: [{ title: "Half an act" }] })));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent(
      "The page did not understand the agent. Reload the page, in case the agent has a newer version.",
    );
  await expect.element(page.getByText("Half an act")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("says so when an error is not the agent's own", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.html("<h1>Bad gateway</h1>", { status: 502 })));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent("The acts could not be loaded. To try again, reload the page.");
  await expectAccessible(page);
});

test("does not take an empty reply for an empty list", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json({})));

  const page = await renderPage();

  await expect
    .element(page.getByRole("alert"))
    .toHaveTextContent(
      "The page did not understand the agent. Reload the page, in case the agent has a newer version.",
    );
  await expectAccessible(page);
});

test("shows that the agent holds no act", async () => {
  agent.use(http.get(ACTS, () => HttpResponse.json(actsReply([]))));

  const page = await renderPage();

  await expect.element(page.getByText("0 acts held")).toBeVisible();
  await expect.element(page.getByRole("list")).not.toBeInTheDocument();
  await expectAccessible(page);
});

test("waits while the laws are being loaded, then lists the acts", async () => {
  let tries = 0;
  agent.use(
    http.get(ACTS, () => {
      tries += 1;
      return tries < 3 ? lawsNotStored() : HttpResponse.json(actsReply());
    }),
  );

  const page = await renderPage();

  await expect
    .element(page.getByRole("region", { name: "Acts" }).getByRole("status"))
    .toHaveTextContent(
      "The laws are still being loaded. The page tries again by itself every second.",
    );
  await expectAccessible(page);
  await expect.element(page.getByText("2 acts held"), { timeout: 5000 }).toBeVisible();
  expect(tries).toBe(3);
});

test("goes on waiting for the laws when the machine loses its internet", async () => {
  let tries = 0;
  agent.use(
    http.get(ACTS, () => {
      tries += 1;
      return tries === 1 ? lawsNotStored() : HttpResponse.json(actsReply());
    }),
  );
  const page = await renderPage();
  await expect
    .element(page.getByRole("region", { name: "Acts" }).getByRole("status"))
    .toHaveTextContent(
      "The laws are still being loaded. The page tries again by itself every second.",
    );

  loseInternet();

  await expect.element(page.getByText("2 acts held"), { timeout: 5000 }).toBeVisible();
});
