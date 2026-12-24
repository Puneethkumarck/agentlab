import { z } from "zod";

export const actShape = z.object({
  key: z.string(),
  shortName: z.string(),
  title: z.string(),
  identifier: z.string(),
  version: z.iso.date(),
  origin: z.string(),
  licence: z.string(),
  provisions: z.int().nonnegative(),
  jurisdiction: z.string(),
  notice: z.string(),
  missingAmendments: z.array(z.string()),
  local: z.boolean(),
});

export const notPresentActShape = actShape.pick({
  key: true,
  shortName: true,
  title: true,
  identifier: true,
  version: true,
  origin: true,
  licence: true,
  jurisdiction: true,
});

export const actsShape = z.object({
  acts: z.array(actShape),
  notPresent: z.array(notPresentActShape),
  notice: z.string(),
});

export type Act = z.infer<typeof actShape>;
export type NotPresentAct = z.infer<typeof notPresentActShape>;
export type Acts = z.infer<typeof actsShape>;
