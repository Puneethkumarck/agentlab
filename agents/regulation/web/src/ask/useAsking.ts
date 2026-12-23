import { useMutation } from "@tanstack/react-query";
import { useRef, useState } from "react";

import { type AgentFailure, type Failure, send } from "../shared/api/read";
import { untilTheLawsAreStored } from "../shared/api/untilTheLawsAreStored";
import { type Answered, type Ended, type Question, questionShape } from "./questionShape";

type QuestionRequest = { question: string; acts: string[] };

export type Asking =
  | { state: "ready" }
  | { state: "waiting"; failure: Failure }
  | { state: "working"; since: number }
  | { state: "answered"; question: string; run: Answered }
  | { state: "ended"; question: string; run: Ended }
  | { state: "failed"; failure: Failure };

/** Sends one question for each call, and none while another is still going. */
export function useAsking(): { asking: Asking; ask: (request: QuestionRequest) => void } {
  // Set in the click itself: the mutation shows that it is pending only a moment later.
  const going = useRef(false);
  const [tries, setTries] = useState({ sent: 0, lastAt: 0 });
  const mutation = useMutation<Question, AgentFailure, QuestionRequest>({
    mutationFn: (request) => {
      setTries(({ sent }) => ({ sent: sent + 1, lastAt: Date.now() }));
      return send("/v1/questions", request, questionShape);
    },
    onSettled: () => {
      going.current = false;
    },
    // A question costs money. This sends it again only when the agent refused it before any model.
    ...untilTheLawsAreStored,
  });

  function ask(request: QuestionRequest) {
    if (!going.current) {
      going.current = true;
      setTries({ sent: 0, lastAt: Date.now() });
      mutation.mutate(request);
    }
  }

  function asking(): Asking {
    switch (mutation.status) {
      case "idle":
        return { state: "ready" };
      case "pending":
        // The last refusal stays while the next try runs, so only the count tells the two apart.
        return mutation.failureReason !== null && mutation.failureCount === tries.sent
          ? { state: "waiting", failure: mutation.failureReason.failure }
          : { state: "working", since: tries.lastAt };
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
