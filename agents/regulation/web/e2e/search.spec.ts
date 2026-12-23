import { expect, test } from "@playwright/test";
import { z } from "zod";

import { provisionShape, searchShape } from "../src/search/searchShape";
import { refusalShape } from "../src/shared/api/read";
import { expectAccessible } from "./expectAccessible";

const strictSearch = searchShape.extend({ results: z.array(provisionShape.strict()) }).strict();

test("searches an act with the keyboard alone, and asks no model", async ({ page, request }) => {
  await page.goto("/");
  await expect(page.getByRole("checkbox", { name: "Lantern Regulation" })).toBeVisible();
  const reply = page.waitForResponse("/v1/searches");

  await page.keyboard.press("Tab");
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
  const search = page.getByRole("region", { name: "Search the provisions" });
  await expect(search.getByRole("status")).toHaveText(`${String(results.length)} provisions found`);
  await expect(search.getByRole("heading", { level: 3 })).toHaveText(
    results.map((found) => found.pinpoint),
  );
  expect(results.map((found) => found.address)).toContain("lantern:3(1)(a)");
  await expect(
    search.getByRole("listitem").filter({ hasText: "test each paper lantern before its sale" }),
  ).not.toHaveCount(0);
  await expectAccessible(page);
  const asked = await request.get(`${process.env["MODEL_URL"]}/__admin/requests`);
  expect(await asked.json()).toMatchObject({ meta: { total: 0 } });
});

test("explains words that only the agent can refuse", async ({ page }) => {
  await page.goto("/");
  await page.getByRole("searchbox").fill("각 ".repeat(199));
  const reply = page.waitForResponse("/v1/searches");

  await page.getByRole("button", { name: "Search" }).click();

  const refused = await reply;
  expect(refused.status()).toBe(400);
  expect(refusalShape.strict().parse(await refused.json()).code).toBe("AGL-REG-0003");
  await expect(page.getByRole("alert")).toContainText("Use fewer or shorter words");
  await expectAccessible(page);
});
