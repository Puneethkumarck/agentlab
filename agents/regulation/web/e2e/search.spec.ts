import { expect, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { expectNoUnscriptedCall } from "./scriptedModel";
import { strictRefusal, strictSearch } from "./strictShapes";

test("searches an act with the keyboard alone, and asks no model", async ({ page, request }) => {
  await page.goto("/");
  const search = page.getByRole("region", { name: "Search the provisions" });
  await expect(search.getByRole("checkbox", { name: "Lantern Regulation" })).toBeVisible();
  const reply = page.waitForResponse("/v1/searches");

  // The question, its act and its button come first.
  for (let stop = 0; stop < 4; stop += 1) {
    await page.keyboard.press("Tab");
  }
  await page.keyboard.type("test before the sale");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Space");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");

  const answered = await reply;
  expect(answered.request().postDataJSON()).toEqual({
    words: "test before the sale",
    acts: ["lantern"],
  });
  const { results } = strictSearch.parse(await answered.json());
  await expect(search.getByRole("status")).toHaveText(`${String(results.length)} provisions found`);
  await expect(search.getByRole("heading", { level: 3 })).toHaveText(
    results.map((found) => found.pinpoint),
  );
  expect(results.map((found) => found.address)).toContain("lantern:3(1)");
  await expect(
    search.getByRole("listitem").filter({ hasText: "test each paper lantern before its sale" }),
  ).not.toHaveCount(0);
  await expectAccessible(page);
  await expectNoUnscriptedCall(request);
});

test("explains words that only the agent can refuse", async ({ page }) => {
  await page.goto("/");
  await page.getByRole("searchbox").fill("각 ".repeat(199));
  const reply = page.waitForResponse("/v1/searches");

  await page.getByRole("button", { name: "Search" }).click();

  const refused = await reply;
  expect(refused.status()).toBe(400);
  expect(strictRefusal.parse(await refused.json()).code).toBe("AGL-REG-0003");
  await expect(page.getByRole("alert")).toContainText("Use fewer or shorter words");
  await expectAccessible(page);
});
