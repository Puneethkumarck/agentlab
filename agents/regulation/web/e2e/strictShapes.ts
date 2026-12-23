import { z } from "zod";

import { provisionShape, searchShape } from "../src/search/searchShape";
import { actShape, actsShape } from "../src/shared/acts/actsShape";
import { refusalShape } from "../src/shared/api/read";

// These refuse fields the page does not know, so a change on either side shows.
export const strictActs = actsShape.extend({ acts: z.array(actShape.strict()) }).strict();
export const strictSearch = searchShape
  .extend({ results: z.array(provisionShape.strict()) })
  .strict();
export const strictRefusal = refusalShape.strict();
