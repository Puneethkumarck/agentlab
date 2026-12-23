import type { AgentFailure } from "./read";

/** Sends a free call again while the agent stores its laws, and after no other failure. */
export const untilTheLawsAreStored = {
  retry: (_failures: number, { failure }: AgentFailure) => failure.kind === "lawsNotStored",
  retryDelay: (_failures: number, { failure }: AgentFailure) =>
    failure.kind === "lawsNotStored" ? failure.seconds * 1000 : 0,
  // The agent usually runs on this machine, so it can be reached without internet.
  networkMode: "always",
} as const;
