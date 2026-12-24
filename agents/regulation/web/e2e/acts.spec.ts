import { expect, test } from "@playwright/test";

import { expectAccessible } from "./expectAccessible";
import { expectNoOtherModelCall } from "./scriptedModel";
import { strictActs, strictRefusal } from "./strictShapes";

test("shows the acts the agent holds", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  const reply = page.waitForResponse("/v1/acts");

  await page.goto("/");

  const held = strictActs.parse(await (await reply).json());
  await expect(page).toHaveTitle("Regulation assistant");
  const acts = page.getByRole("region", { name: "Acts" });
  await expect(acts.getByRole("heading", { level: 3 })).toHaveText([
    "Lantern Islands",
    "Not present here",
  ]);
  await expect(acts.getByRole("heading", { level: 4 })).toHaveText(
    [...held.acts, ...held.notPresent].map((a) => a.title),
  );
  expect(held.notPresent.map(({ key }) => key)).toEqual(["chime"]);
  await expect(page.getByText("1 act held")).toBeVisible();
  for (const { notice, missingAmendments } of held.acts) {
    await expect(acts.getByText(notice)).toBeVisible();
    await expect(acts.getByText(missingAmendments.join())).toBeVisible();
  }
  await expectAccessible(page);
  expect(errors).toEqual([]);
});

test("keeps an unknown address below the API an error of the agent", async ({ request }) => {
  const reply = await request.get("/v1/nothing");

  expect(reply.status()).toBe(404);
  expect(strictRefusal.parse(await reply.json()).code).toBe("AGL-REG-0003");
});

test("asks no model for the list of acts", async ({ page, request }) => {
  await page.goto("/");
  await expect(page.getByText("1 act held")).toBeVisible();

  await expectNoOtherModelCall(request);
});

test("lets no browser keep the page of an older agent", async ({ request }) => {
  const reply = await request.get("/");

  expect(reply.headers()["cache-control"]).toBe("no-cache");
  // Every file in the jar carries the same date, so an old page would pass for the current one.
  expect(reply.headers()["last-modified"]).toBeUndefined();
});
