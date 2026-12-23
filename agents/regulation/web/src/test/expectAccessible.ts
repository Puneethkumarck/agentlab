import axe from "axe-core";
import { expect } from "vitest";

const WCAG_22_AA = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"];

export const expectAccessible = async (page: { container: Element }): Promise<void> => {
  const { violations } = await axe.run(page.container, {
    runOnly: { type: "tag", values: WCAG_22_AA },
  });
  expect(violations.map(({ id, nodes }) => `${id}: ${nodes.map((n) => n.html).join(", ")}`)).toEqual(
    [],
  );
};
