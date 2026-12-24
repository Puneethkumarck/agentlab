import { expect, test } from "vitest";

import config from "../../vite.config";

test("gives the component tests no way to an agent, which may hold a key", () => {
  expect(config.server?.proxy).toBeUndefined();
});
