import { expect, type Page, test } from "@playwright/test";

import { ANSWER, CLAIM, questionFor, READ, scriptModel } from "./scriptedModel";

/** Goes one stop on, and names it once its outline can be seen. */
const goOn = async (page: Page): Promise<string> => {
  await page.keyboard.press("Tab");
  const focused = page.locator(":focus");
  await expect(focused).toBeInViewport({ ratio: 1 });
  await expect(focused).toHaveCSS("outline-style", "solid");
  await expect(focused).toHaveCSS("outline-width", "3px");
  return focused.evaluate((element) =>
    element instanceof HTMLInputElement || element instanceof HTMLTextAreaElement
      ? (element.labels?.[0]?.textContent ?? "")
      : element.textContent,
  );
};

const goOnTo = async (page: Page, count: number): Promise<string[]> => {
  const stops: string[] = [];
  while (stops.length < count) {
    stops.push(await goOn(page));
  }
  return stops;
};

test("leads through the question, its answer, the search and the acts by keyboard", async ({
  page,
  request,
}, { project }) => {
  const question = questionFor(project.name, "What can a keeper do without a mouse?");
  await scriptModel(request, question, [READ, ANSWER]);
  await page.goto("/");
  await expect(page.getByText("1 act held")).toBeVisible();

  const toTheQuestion = await goOnTo(page, 1);
  await page.keyboard.type(question);
  const toAsking = await goOnTo(page, 2);
  await page.keyboard.press("Enter");
  await expect(page.getByText(CLAIM)).toBeVisible();
  const toTheWords = await goOnTo(page, 2);
  await page.keyboard.type("lantern");
  const toSearching = await goOnTo(page, 2);
  await page.keyboard.press("Enter");
  await expect(page.getByText(/\d provisions? found/)).toBeVisible();
  const toTheActs = await goOnTo(page, 1);

  expect([...toTheQuestion, ...toAsking, ...toTheWords, ...toSearching, ...toTheActs]).toEqual([
    "Your question",
    "Lantern Regulation",
    "Ask",
    "Official text of Lantern Regulation",
    "Words to search for",
    "Lantern Regulation",
    "Search",
    "Official text of Lantern Regulation",
  ]);
});

test("moves nothing when the system asks for reduced motion", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  const button = page.getByRole("button", { name: "Ask" });

  await button.evaluate((element: HTMLElement) => {
    element.style.animation = "spin 1s infinite";
    element.style.transition = "opacity 1s";
  });

  await expect(button).toHaveCSS("animation-name", "none");
  await expect(button).toHaveCSS("transition-property", "none");
  await expect(page.locator("html")).toHaveCSS("scroll-behavior", "auto");
});
