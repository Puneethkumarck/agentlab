import { explain } from "../shared/api/explain";
import type { Failure } from "../shared/api/read";

export function explainSearch(failure: Failure): string {
  if (failure.kind === "refused" && failure.code === "AGL-REG-0003") {
    return "The agent cannot read this search (AGL-REG-0003). Use fewer or shorter words, or fewer acts, then search again.";
  }
  if (failure.kind === "refused" && failure.code === "AGL-REG-0200") {
    return "The agent no longer holds an act you chose (AGL-REG-0200). Reload the page to see the acts it holds.";
  }
  return explain(failure, "The search failed", "search again");
}
