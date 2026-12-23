import { refusalShape, type Refusal } from "../shared/api/read";

export const refusalReply = (code: string): Refusal =>
  refusalShape.parse({
    code,
    status: "Internal Server Error",
    message: "Something went wrong",
    details: null,
  });
