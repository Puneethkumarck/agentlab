import { expect, test } from "@playwright/test";

import { otherSite } from "./otherSite";

test("loads only files of its own, and nothing is blocked or missing", async ({
  page,
  baseURL,
}) => {
  const console: string[] = [];
  const replies: { url: string; status: number; policy: string | undefined }[] = [];
  page.on("console", (message) => console.push(message.text()));
  page.on("requestfailed", (request) => console.push(`failed: ${request.url()}`));
  page.on("response", (reply) =>
    replies.push({
      url: reply.url(),
      status: reply.status(),
      policy: reply.headers()["content-security-policy"],
    }),
  );

  await page.goto("/");
  await expect(page.getByText("1 act held")).toBeVisible();
  const icon = await page.request.get(
    (await page.locator("link[rel=icon]").getAttribute("href")) ?? "no icon",
  );

  expect(icon.status()).toBe(200);
  expect(console).toEqual([]);
  expect(replies.length).toBeGreaterThanOrEqual(4);
  for (const { url, status, policy } of replies) {
    expect(url.startsWith(`${baseURL}/`), url).toBe(true);
    expect(status, url).toBe(200);
    expect(policy, url).toContain("frame-ancestors 'none'");
  }
});

test("shows itself in no frame of another site", async ({ page, baseURL }) => {
  const site = await otherSite(`<iframe title="agent" src="${baseURL}/"></iframe>`);
  const framed = page.waitForResponse(`${baseURL}/`);

  await page.goto(site.url);

  expect((await framed).status()).toBe(200);
  // Chromium puts an error page of its own in the place of a page it may not frame.
  await expect
    .poll(() => page.frames().map((frame) => frame.url()))
    .toEqual([site.url, "chrome-error://chromewebdata/"]);
  site.close();
});
