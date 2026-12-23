import { explain } from "../shared/api/explain";
import type { Failure } from "../shared/api/read";
import type { Asking } from "./useAsking";

const MAY_HAVE_COST = "may still have cost money.";

/** What the page announces about a question, except a failure, which is an alert. */
export function progressOf(asking: Asking): string {
  switch (asking.state) {
    case "ready":
    case "failed":
      return "";
    case "waiting":
      return explainFailure(asking.failure);
    case "working":
      return "The agent is working on your question. This usually takes some seconds, and at most two minutes.";
    case "answered": {
      const { length } = asking.run.answer.claims;
      return length === 1 ? "Answered, with 1 claim." : `Answered, with ${String(length)} claims.`;
    }
    case "ended":
      return `The agent ended without an answer (${asking.run.errorCode}).`;
  }
}

export function explainFailure(failure: Failure): string {
  switch (failure.kind) {
    case "lawsNotStored":
      return explain(failure, "The question failed", "ask again");
    case "unreachable":
      return `The connection to the agent was lost, or it is not running. The question ${MAY_HAVE_COST} Check the agent before you ask again.`;
    case "refused":
      return `The question failed${failure.code === null ? "" : ` (${failure.code})`}. It ${MAY_HAVE_COST} To try again, ask again.`;
    case "notUnderstood":
      return `The page did not understand the agent, which may have a newer version. The question ${MAY_HAVE_COST} Copy it before you reload the page: that empties the box.`;
  }
}
