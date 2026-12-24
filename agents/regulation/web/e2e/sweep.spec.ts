import { expect, type Locator, type Page, test } from "@playwright/test";

import { ANSWER, CLAIM, modelCallsAbout, questionFor, READ, scriptModel } from "./scriptedModel";
import { strictActs, strictRun, strictSearch } from "./strictShapes";

/**
 * Goes one stop on, and expects to find it there with its whole outline inside the window. A browser
 * scrolls a text box only until its caret shows, so the lower edge of a tall one may stay below.
 */
const goOnTo = async (page: Page, stop: Locator): Promise<void> => {
  await page.keyboard.press("Tab");
  await expect(stop).toBeFocused();
  await expect(stop).toHaveCSS("outline-style", "solid");
  await expect(stop).toHaveCSS("outline-width", "3px");
  await expect
    .poll(() =>
      stop.evaluate((element) => {
        const { outlineWidth, outlineOffset } = getComputedStyle(element);
        const reach = Number.parseFloat(outlineWidth) + Number.parseFloat(outlineOffset);
        const { top, right, bottom, left } = element.getBoundingClientRect();
        return (
          top >= reach &&
          left >= reach &&
          (element instanceof HTMLTextAreaElement ||
            bottom + reach <= document.documentElement.clientHeight) &&
          right + reach <= document.documentElement.clientWidth
        );
      }),
    )
    .toBe(true);
};

for (const [size, viewport] of [
  ["on a desk", { width: 1280, height: 720 }],
  ["at 400 % zoom", { width: 320, height: 256 }],
] as const) {
  test(`leads through the question, the answer, the search and the acts by keyboard ${size}`, async ({
    page,
    request,
  }, { project }) => {
    const question = questionFor(project.name, `What can a keeper do without a mouse ${size}?`);
    await scriptModel(request, question, [READ, ANSWER]);
    await page.setViewportSize(viewport);
    const held = page.waitForResponse("/v1/acts");
    const asked = page.waitForResponse("/v1/questions");
    const searched = page.waitForResponse("/v1/searches");
    const ask = page.getByRole("region", { name: "Ask a question" });
    const search = page.getByRole("region", { name: "Search the provisions" });
    const acts = page.getByRole("region", { name: "Acts", exact: true });
    await page.goto("/");
    strictActs.parse(await (await held).json());
    await expect(acts.getByText("1 act held")).toBeVisible();

    await goOnTo(page, ask.getByRole("textbox"));
    await page.keyboard.type(question);
    await goOnTo(page, ask.getByRole("checkbox"));
    await goOnTo(page, ask.getByRole("button"));
    await page.keyboard.press("Enter");
    strictRun.parse(await (await asked).json());
    await expect(ask.getByText(CLAIM)).toBeVisible();
    await goOnTo(page, ask.getByRole("link"));
    await goOnTo(page, search.getByRole("searchbox"));
    await page.keyboard.type("lantern");
    await goOnTo(page, search.getByRole("checkbox"));
    await goOnTo(page, search.getByRole("button"));
    await page.keyboard.press("Enter");
    strictSearch.parse(await (await searched).json());
    await expect(search.getByRole("status")).toContainText("found");
    await goOnTo(page, acts.getByRole("link", { name: "Official text of Lantern Regulation" }));

    expect(await modelCallsAbout(request, question)).toBe(2);
  });
}

test("moves nothing when the system asks for reduced motion", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  const button = page.getByRole("button", { name: "Ask" });

  await button.evaluate((element: HTMLElement) => {
    element.style.animation = "spin 1s infinite";
    element.style.transition = "opacity 1s";
    element.style.scrollBehavior = "smooth";
  });

  await expect(button).toHaveCSS("animation-name", "none");
  await expect(button).toHaveCSS("transition-property", "none");
  await expect(button).toHaveCSS("scroll-behavior", "auto");
});
