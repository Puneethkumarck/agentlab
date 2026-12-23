import { expect, type Response, test } from "@playwright/test";

import { otherSite } from "./otherSite";

const CLOSED = {
  "content-security-policy":
    "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; form-action 'none'; base-uri 'none'; frame-ancestors 'none'",
  "x-frame-options": "DENY",
  "x-content-type-options": "nosniff",
  "referrer-policy": "no-referrer",
};

test("loads only files of its own, each closed to other sites, and nothing is blocked", async ({
  page,
  baseURL,
}) => {
  const complaints: string[] = [];
  const replies: Response[] = [];
  page.on("console", (message) => complaints.push(message.text()));
  page.on("requestfailed", (request) => complaints.push(`failed: ${request.url()}`));
  page.on("response", (reply) => replies.push(reply));

  await page.goto("/");

  await expect(page.getByText("1 act held")).toBeVisible();
  expect(complaints).toEqual([]);
  // The page, its script, its style sheet and the acts.
  expect(replies.length).toBeGreaterThanOrEqual(4);
  for (const reply of replies) {
    expect(reply.url().startsWith(`${baseURL}/`), reply.url()).toBe(true);
    expect(reply.status(), reply.url()).toBe(200);
    expect(reply.headers(), reply.url()).toMatchObject(CLOSED);
  }
});

test("may show its own icon", async ({ page }) => {
  await page.goto("/");

  const width = await page.evaluate(async () => {
    const icon = new Image();
    icon.src = "/icon.svg";
    await icon.decode();
    return icon.naturalWidth;
  });

  expect(width).toBeGreaterThan(0);
});

test("shows itself in no frame of another site", async ({ page, baseURL }) => {
  const site = await otherSite(`<iframe title="agent" src="${baseURL}/"></iframe>`);
  try {
    const framed = page.waitForResponse(`${baseURL}/`);

    await page.goto(site.url);

    expect((await framed).status()).toBe(200);
    // Chromium puts an error page of its own in the place of a page it may not frame.
    await expect
      .poll(() => page.frames().map((frame) => frame.url()))
      .toEqual([site.url, "chrome-error://chromewebdata/"]);
  } finally {
    site.close();
  }
});

test("takes no question from a script of another site", async ({ page, baseURL, request }) => {
  const site = await otherSite("<h1>Another site</h1>");
  try {
    const asked = page.waitForRequest(`${baseURL}/v1/questions`);
    await page.goto(site.url);

    const outcome = await page.evaluate(
      (address) =>
        fetch(address, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ question: "How many lanterns?", acts: [] }),
        }).then(
          () => "sent",
          () => "refused by the browser",
        ),
      `${baseURL}/v1/questions`,
    );

    expect(outcome).toBe("refused by the browser");
    expect((await asked).failure()?.errorText).toBe("net::ERR_FAILED");
    const model = await request.get(`${process.env["MODEL_URL"]}/__admin/requests`);
    expect(await model.json()).toMatchObject({ meta: { total: 0 } });
  } finally {
    site.close();
  }
});
