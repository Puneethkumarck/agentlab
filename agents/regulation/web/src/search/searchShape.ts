import { z } from "zod";

export const provisionShape = z.object({
  address: z.string(),
  pinpoint: z.string(),
  articleTitle: z.string(),
  text: z.string(),
  meaningRank: z.int().nullish(),
  wordRank: z.int().nullish(),
  jurisdiction: z.string(),
});

export const searchShape = z.object({ results: z.array(provisionShape) });

export type Provision = z.infer<typeof provisionShape>;
export type Search = z.infer<typeof searchShape>;
