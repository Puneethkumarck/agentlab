import { http, HttpResponse } from "msw";
import { beforeEach, expect, test } from "vitest";
import { page as browser } from "vitest/browser";

import { actsReply, lanternAct } from "./test/actsReply";
import { agent } from "./test/agent";
import { cutOff } from "./test/cutOff";
import { expectAccessible } from "./test/expectAccessible";
import { refusalReply } from "./test/refusalReply";
import { renderPage } from "./test/renderPage";
import { answeredReply, claim, endedReply } from "./test/runReply";
import { foundProvision, searchReply } from "./test/searchReply";

const WIDE = "Rehypothecation".repeat(8);

const useEveryView = async () => {
  const page = await renderPage();
  await page.getByRole("textbox", { name: "Your question" }).fill(WIDE);
  await page.getByRole("button", { name: "Ask" }).click();
  await page.getByRole("searchbox").fill("sale");
  await page.getByRole("button", { name: "Search" }).click();
  await expect.element(page.getByText(/\d provisions? found/)).toBeInTheDocument();
  return page;
};

beforeEach(async () => {
  // What a window of 1280 by 1024 becomes at 400 % zoom.
  await browser.viewport(320, 256);
  agent.use(
    http.get("/v1/acts", () => HttpResponse.json(actsReply([lanternAct()]))),
    http.post("/v1/searches", () => HttpResponse.json(searchReply([foundProvision()]))),
    http.post("/v1/questions", () => HttpResponse.json(answeredReply())),
  );
});

test("lets a screen reader jump between the views and to the answer", async () => {
  const page = await useEveryView();

  await expect.element(page.getByRole("list", { name: "Claims" })).toBeInTheDocument();
  await expect.element(page.getByRole("banner")).toBeInTheDocument();
  const main = page.getByRole("main");
  for (const name of ["Ask a question", "Search the provisions", "Acts"]) {
    await expect.element(main.getByRole("region", { name, exact: true })).toBeInTheDocument();
  }
  const headings = page.getByRole("heading").elements();
  expect(headings.map(({ tagName, textContent }) => `${tagName} ${textContent}`)).toEqual([
    "H1 Regulation assistant",
    "H2 Ask a question",
    "H3 Answer",
    "H4 Acts cited",
    "H2 Search the provisions",
    "H3 Article 3(1), point (a), Lantern Regulation",
    "H2 Acts",
    "H3 Lantern Islands",
    "H4 Regulation on lanterns",
  ]);
  await expectAccessible(page);
});

test("puts a heading above the reason why there is no answer", async () => {
  agent.use(
    http.post("/v1/questions", () => HttpResponse.json(endedReply("TIMEOUT", "AGL-REG-0008"))),
  );

  const page = await useEveryView();

  const heading = page.getByRole("heading", { level: 3, name: "No answer" });
  await expect.element(heading).toBeInTheDocument();
  const reason = page.getByText(/ran out of time/).element();
  expect(heading.element().compareDocumentPosition(reason)).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
});

test.each([
  [
    "an answer",
    () =>
      HttpResponse.json(
        answeredReply({
          claims: [
            claim({
              text: WIDE,
              citations: [{ address: "a", pinpoint: WIDE, text: WIDE }],
              jurisdictions: [WIDE],
            }),
          ],
          acts: [
            {
              key: "a",
              shortName: WIDE,
              version: "2024-01-09",
              origin: WIDE,
              jurisdiction: WIDE,
              notice: WIDE,
              missingAmendments: [WIDE],
            },
          ],
          notice: WIDE,
        }),
      ),
  ],
  [
    "an ending without an answer",
    () =>
      HttpResponse.json(
        endedReply("NOT_FOUND", "AGL-REG-0005", { missingPart: WIDE, outsideAct: WIDE }),
      ),
  ],
  [
    "a failure",
    () => HttpResponse.json(refusalReply(`AGL-REG-0002${WIDE}`, WIDE), { status: 503 }),
  ],
])(
  "cuts nothing off at 320 pixels beside %s with words wider than the screen",
  async (_what, run) => {
    const act = lanternAct({
      shortName: WIDE,
      title: WIDE,
      identifier: WIDE,
      licence: WIDE,
      jurisdiction: WIDE,
      notice: WIDE,
      missingAmendments: [WIDE],
    });
    const provision = foundProvision({
      pinpoint: WIDE,
      articleTitle: WIDE,
      text: WIDE,
      jurisdiction: WIDE,
    });
    agent.use(
      http.get("/v1/acts", () => HttpResponse.json(actsReply([act]))),
      http.post("/v1/searches", () => HttpResponse.json(searchReply([provision]))),
      http.post("/v1/questions", run),
    );

    const page = await useEveryView();

    await expect
      .element(page.getByRole("button", { name: "Ask" }))
      .toHaveAttribute("aria-disabled", "false");
    await expect.poll(cutOff).toEqual([]);
    await expectAccessible(page);
  },
);
