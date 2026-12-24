import { z } from "zod";

import {
  answeredShape,
  answerShape,
  citationShape,
  citedActShape,
  claimShape,
  endedShape,
} from "../src/ask/runShape";
import { provisionShape, searchShape } from "../src/search/searchShape";
import { actShape, actsShape, notPresentActShape } from "../src/shared/acts/actsShape";
import { refusalShape } from "../src/shared/api/read";

// These refuse fields the page does not know, so a change on either side shows.
export const strictActs = actsShape
  .extend({ acts: z.array(actShape.strict()), notPresent: z.array(notPresentActShape.strict()) })
  .strict();
export const strictSearch = searchShape
  .extend({ results: z.array(provisionShape.strict()) })
  .strict();
export const strictRefusal = refusalShape.strict();
const strictAnswer = answerShape
  .extend({
    claims: z.array(claimShape.extend({ citations: z.array(citationShape.strict()) }).strict()),
    acts: z.array(citedActShape.strict()),
  })
  .strict();
export const strictRun = z.union([
  answeredShape.extend({ answer: strictAnswer }).strict(),
  endedShape
    .extend({
      outcome: z.enum([
        "NOT_FOUND",
        "INVALID_ANSWER",
        "STEP_LIMIT",
        "BUDGET_EXHAUSTED",
        "TIMEOUT",
        "STAGNATED",
        "GUARD_TRIPPED",
        "MODEL_REFUSED",
      ]),
    })
    .strict(),
]);
