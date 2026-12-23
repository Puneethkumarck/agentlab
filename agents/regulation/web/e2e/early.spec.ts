import { expect, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";

test("waits for an agent that is still storing its laws, then goes on without a click", async ({
  page,
  request,
}) => {
  test.setTimeout(90_000);
  const control = process.env["EARLY_URL"] ?? "";
  const started = await request.post(control, { timeout: 60_000 });
  const held = started.headers()["location"] ?? "";
  await page.goto(await started.text());
  const search = page.getByRole("region", { name: "Search the provisions" });
  await search.getByRole("searchbox").fill("test before the sale");
  await search.getByRole("button", { name: "Search" }).click();
  const waiting =
    "The laws are still being loaded. The page tries again by itself every 5 seconds.";
  await expect(page.getByRole("region", { name: "Acts" }).getByRole("status")).toHaveText(waiting);
  await expect(search.getByRole("status")).toHaveText(waiting);
  await expectAccessible(page);

  await request.delete(`${control}${held}`);

  await expect(page.getByText("1 act held")).toBeVisible({ timeout: 30_000 });
  await expect(search.getByRole("heading", { level: 3 })).not.toHaveCount(0, { timeout: 30_000 });
  await expectAccessible(page);
});
