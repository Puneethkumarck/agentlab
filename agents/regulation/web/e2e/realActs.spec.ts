import { expect, test } from "@playwright/test";

import { cutOff } from "../src/test/cutOff";
import { expectAccessible } from "./expectAccessible";
import { startAgent } from "./ownAgent";
import { strictActs, strictSearch } from "./strictShapes";

// RealActsIntegrationTest fails when a search can find a longer one.
const LONGEST = "genius:4(a)";

test("shows the longest provision a search finds in the real acts at 400 % zoom without cutting it off", async ({
  page,
  request,
}) => {
  test.setTimeout(240_000);
  const { url } = await startAgent(request, "real");
  // What a window of 1280 by 1024 becomes at 400 % zoom.
  await page.setViewportSize({ width: 320, height: 256 });
  const acts = page.waitForResponse("**/v1/acts");
  await page.goto(url);
  strictActs.parse(await (await acts).json());
  const search = page.getByRole("region", { name: "Search the provisions" });
  await search
    .getByRole("searchbox")
    .fill("standards for the issuance of payment stablecoins: reserves on at least 1 to 1 basis");
  await search.getByRole("checkbox", { name: "GENIUS Act" }).check();
  const reply = page.waitForResponse("**/v1/searches");

  await search.getByRole("button", { name: "Search" }).click();

  const { results } = strictSearch.parse(await (await reply).json());
  const longest = results.find((provision) => provision.address === LONGEST);
  expect(longest?.text.length).toBeGreaterThan(20_000);
  const heading = page.getByRole("heading", { name: longest?.pinpoint ?? "", exact: true });
  await expect(search.getByRole("listitem").filter({ has: heading })).toContainText(
    longest?.text.slice(-200) ?? "not found",
  );
  await expect.poll(() => page.evaluate(cutOff)).toEqual([]);
  await expectAccessible(page);
});
