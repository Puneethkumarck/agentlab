import { HttpResponse } from "msw";

import { refusalShape, type Refusal } from "../shared/api/read";

export const refusalReply = (code: string): Refusal =>
  refusalShape.parse({
    code,
    status: "Internal Server Error",
    message: "Something went wrong",
    details: null,
  });

export const lawsNotStored = () =>
  HttpResponse.json(refusalReply("AGL-REG-0203"), {
    status: 503,
    headers: { "Retry-After": "1" },
  });
