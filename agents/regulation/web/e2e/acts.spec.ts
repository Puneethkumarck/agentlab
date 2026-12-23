import { AxeBuilder } from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { z } from "zod";

import { actShape, actsShape } from "../src/acts/actsShape";

const strictActs = actsShape.extend({ acts: z.array(actShape.strict()) }).strict();

test("shows the acts the agent holds", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  const reply = page.waitForResponse("/v1/acts");

  await page.goto("/");

  const held = strictActs.parse(await (await reply).json());
  await expect(page).toHaveTitle("Regulation assistant");
  await expect(page.getByRole("heading", { level: 3 })).toHaveText(held.acts.map((a) => a.title));
  await expect(page.getByText("1 act held")).toBeVisible();
  await expect(page.getByText(held.notice)).toBeVisible();
  const { violations } = await new AxeBuilder({ page })
    .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"])
    .analyze();
  expect(violations).toEqual([]);
  expect(errors).toEqual([]);
});

test("keeps an unknown address below the API an error of the agent", async ({ request }) => {
  const reply = await request.get("/v1/nothing");

  expect(reply.status()).toBe(404);
  expect(await reply.json()).toMatchObject({ code: "AGL-REG-0003" });
});
