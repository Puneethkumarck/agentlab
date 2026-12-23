import { explain } from "../shared/api/explain";
import type { Failure } from "../shared/api/read";
import type { Asking } from "./useAsking";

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
  return failure.kind === "unreachable"
    ? "The connection to the agent was lost, or it is not running. The question may still have cost money. Check the agent before you ask again."
    : explain(failure, "The question failed", "ask again");
}
