import { expect, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { strictActs, strictRefusal, strictSearch } from "./strictShapes";

test("waits for an agent that is still storing its laws, then goes on without a click", async ({
  page,
  request,
}) => {
  test.setTimeout(90_000);
  const control = process.env["EARLY_URL"] ?? "";
  const started = await request.post(control, { timeout: 60_000 });
  expect(started.status()).toBe(201);
  const held = started.headers()["location"] ?? "";
  const refusal = page.waitForResponse("**/v1/acts");
  await page.goto(await started.text());
  const refused = await refusal;
  expect(refused.status()).toBe(503);
  expect(refused.headers()["retry-after"]).toBe("5");
  expect(strictRefusal.parse(await refused.json()).code).toBe("AGL-REG-0203");
  const search = page.getByRole("region", { name: "Search the provisions" });
  await search.getByRole("searchbox").fill("test before the sale");
  await search.getByRole("button", { name: "Search" }).click();
  const waiting =
    "The laws are still being loaded. The page tries again by itself every 5 seconds.";
  await expect(page.getByRole("region", { name: "Acts" }).getByRole("status")).toHaveText(waiting);
  await expect(search.getByRole("status")).toHaveText(waiting);
  await expectAccessible(page);
  const acts = page.waitForResponse((reply) => reply.url().endsWith("/v1/acts") && reply.ok());
  const found = page.waitForResponse((reply) => reply.url().endsWith("/v1/searches") && reply.ok());

  await request.delete(`${control}${held}`);

  strictActs.parse(await (await acts).json());
  const { results } = strictSearch.parse(await (await found).json());
  await expect(page.getByText("1 act held")).toBeVisible();
  await expect(search.getByRole("heading", { level: 3 })).toHaveText(
    results.map((provision) => provision.pinpoint),
  );
  await expectAccessible(page);
});
