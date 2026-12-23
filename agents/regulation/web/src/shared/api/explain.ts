import type { Failure } from "./read";

/** Says what went wrong and what to do; `again` is how a person tries again. */
export function explain(failure: Failure, failed: string, again: string): string {
  switch (failure.kind) {
    case "unreachable":
      return `The agent cannot be reached. Check that it is running, then ${again}.`;
    case "lawsNotStored":
      return `The laws are still being loaded. The page tries again by itself every ${
        failure.seconds === 1 ? "second" : `${String(failure.seconds)} seconds`
      }.`;
    case "refused":
      if (failure.code === "AGL-REG-0004") {
        return `The agent has a fault (AGL-REG-0004), and its log says which. To try again, ${again}.`;
      }
      return `${failed}${failure.code === null ? "" : ` (${failure.code})`}. To try again, ${again}.`;
    case "notUnderstood":
      return "The page did not understand the agent. Reload the page, in case the agent has a newer version.";
  }
}
