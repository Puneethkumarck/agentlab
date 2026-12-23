import { useMutation } from "@tanstack/react-query";
import { useRef, useState } from "react";

import { AgentFailure, type Failure, send } from "../shared/api/read";
import { type Answered, type Ended, type Run, runShape } from "./runShape";

type QuestionRequest = { question: string; acts: string[] };

export type Asking =
  | { state: "ready" }
  | { state: "waiting"; failure: Failure }
  | { state: "working"; since: number }
  | { state: "answered"; question: string; run: Answered }
  | { state: "ended"; question: string; run: Ended }
  | { state: "failed"; failure: Failure };

type Going = Extract<Asking, { state: "waiting" | "working" }>;

/** The agent refuses a question before its laws are stored at once, so a longer try is at work. */
const LONGER_THAN_A_REFUSAL = 1000;

/** Sends one question for each call, and none while another is still going. */
export function useAsking(): { asking: Asking; ask: (request: QuestionRequest) => void } {
  // Set in the click itself: the mutation shows that it is pending only a moment later.
  const locked = useRef(false);
  const [going, setGoing] = useState<Going>({ state: "working", since: 0 });
  const mutation = useMutation<Run, AgentFailure, QuestionRequest>({
    mutationFn: (request) => {
      setGoing({ state: "working", since: Date.now() });
      return sendUntilTheLawsAreStored(request, setGoing);
    },
    onSettled: () => {
      locked.current = false;
    },
    retry: false,
    // The agent usually runs on this machine, so it can be reached without internet.
    networkMode: "always",
  });

  function ask(request: QuestionRequest) {
    if (!locked.current) {
      locked.current = true;
      mutation.mutate(request);
    }
  }

  function asking(): Asking {
    switch (mutation.status) {
      case "idle":
        return { state: "ready" };
      case "pending":
        return going;
      case "error":
        return { state: "failed", failure: mutation.error.failure };
      case "success": {
        const { question } = mutation.variables;
        return mutation.data.outcome === "ANSWERED"
          ? { state: "answered", question, run: mutation.data }
          : { state: "ended", question, run: mutation.data };
      }
    }
  }

  return { asking: asking(), ask };
}

/**
 * Sends a question again only when the agent refused it before any model, which costs nothing. The
 * library's own retry would wait for a hidden tab, so that a return to it sent the question.
 */
async function sendUntilTheLawsAreStored(
  request: QuestionRequest,
  tell: (going: Going) => void,
): Promise<Run> {
  const since = Date.now();
  const atWork = setTimeout(() => {
    tell({ state: "working", since });
  }, LONGER_THAN_A_REFUSAL);
  try {
    return await send("/v1/questions", request, runShape);
  } catch (error) {
    if (!(error instanceof AgentFailure) || error.failure.kind !== "lawsNotStored") {
      throw error;
    }
    clearTimeout(atWork);
    const { failure } = error;
    tell({ state: "waiting", failure });
    await new Promise((resolve) => {
      setTimeout(resolve, failure.seconds * 1000);
    });
  } finally {
    clearTimeout(atWork);
  }
  return sendUntilTheLawsAreStored(request, tell);
}
