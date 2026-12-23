import { HttpResponse } from "msw";

import { refusalShape, type Refusal } from "../shared/api/read";

export const refusalReply = (code: string, runId?: string): Refusal =>
  refusalShape.parse({
    code,
    status: "Internal Server Error",
    message: "Something went wrong",
    details: runId === undefined ? null : { errors: { runId: [runId] } },
  });

export const lawsNotStored = () =>
  HttpResponse.json(refusalReply("AGL-REG-0203"), {
    status: 503,
    headers: { "Retry-After": "1" },
  });
