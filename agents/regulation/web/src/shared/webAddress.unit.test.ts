import { expect, test } from "vitest";

import { isWebAddress } from "./webAddress";

test.each(["https://example.org/act", "http://publications.europa.eu/resource/celex/1"])(
  "takes %s for a web address",
  (address) => {
    expect(isWebAddress(address)).toBe(true);
  },
);

test.each(["javascript:alert(1)", "data:text/html,x", "//example.org", "mica", ""])(
  "does not take '%s' for a web address",
  (address) => {
    expect(isWebAddress(address)).toBe(false);
  },
);
