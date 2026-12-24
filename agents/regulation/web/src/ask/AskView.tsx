import { useRef, useState } from "react";

import { ActChoice } from "../shared/acts/ActChoice";
import { useActs } from "../shared/acts/useActs";
import { ErrorMessage } from "../shared/ErrorMessage";
import { problemWith } from "../shared/problemWith";
import { WithCode } from "../shared/WithCode";
import { AnswerView } from "./AnswerView";
import { explainFailure, missingIn, progressOf } from "./explainAsking";
import { Clock } from "./Clock";
import { useAsking } from "./useAsking";

const LIMITS = { longest: 2000, whenBlank: "Type a question." };
const NEAR_THE_LIMIT = 200;

export function AskView() {
  const acts = useActs();
  const box = useRef<HTMLTextAreaElement>(null);
  const [question, setQuestion] = useState("");
  const [chosen, setChosen] = useState<string[]>([]);
  const [problem, setProblem] = useState<string | null>(null);
  const { asking, ask } = useAsking();
  const going = asking.state === "waiting" || asking.state === "working";

  function submit() {
    if (going) {
      return;
    }
    const refusal = problemWith(question, LIMITS);
    setProblem(refusal);
    if (refusal === null) {
      ask({ question: question.trim(), acts: chosen });
    } else {
      box.current?.focus();
    }
  }

  function type(typed: string) {
    setQuestion(typed);
    if (problemWith(typed, LIMITS) === null) {
      setProblem(null);
    }
  }

  return (
    <section aria-labelledby="ask-heading">
      <h2 id="ask-heading" className="text-xl font-semibold">
        Ask a question
      </h2>
      <p className="mt-1 text-sm">Each question costs money: the agent asks a paid model.</p>
      <form
        className="mt-3"
        noValidate
        autoComplete="off"
        onSubmit={(event) => {
          event.preventDefault();
          submit();
        }}
      >
        <label htmlFor="question" className="font-medium">
          Your question
        </label>
        <textarea
          ref={box}
          id="question"
          rows={4}
          autoComplete="off"
          className="mt-1 block w-full rounded border border-slate-500 px-3 py-2"
          value={question}
          aria-invalid={problem !== null}
          aria-describedby={problem === null ? "question-room" : "question-problem question-room"}
          onChange={(event) => {
            type(event.target.value);
          }}
        />
        <p id="question-room" className="text-sm">
          {room(LIMITS.longest - question.trim().length)}
        </p>
        {problem === null ? null : <ErrorMessage id="question-problem" text={problem} />}
        {acts.data === undefined || acts.data.acts.length === 0 ? null : (
          <ActChoice acts={acts.data.acts} chosen={chosen} onChoose={setChosen} />
        )}
        <button
          type="submit"
          aria-disabled={going}
          className="mt-3 rounded bg-blue-800 px-4 py-2 font-medium text-white aria-disabled:cursor-not-allowed aria-disabled:bg-slate-600 dark:bg-blue-300 dark:text-slate-950 dark:aria-disabled:bg-slate-400"
        >
          Ask
        </button>
      </form>
      {asking.state === "answered" || asking.state === "ended" ? (
        <h3 className="mt-3 text-lg font-semibold">
          {asking.state === "answered" ? "Answer" : "No answer"}
        </h3>
      ) : null}
      <output className="mt-3 block text-sm whitespace-pre-line">
        <WithCode text={progressOf(asking)} />
        {asking.state === "ended" ? missingIn(asking.run) : null}
      </output>
      {asking.state === "working" ? (
        <p className="text-sm">
          Time passed: <Clock since={asking.since} />.{" "}
          <span>Closing the page may not stop the cost.</span>
        </p>
      ) : null}
      {asking.state === "failed" ? <ErrorMessage text={explainFailure(asking.failure)} /> : null}
      {asking.state === "failed" && asking.failure.kind === "refused" ? (
        <RunId id={asking.failure.runId} />
      ) : null}
      {asking.state === "answered" || asking.state === "ended" ? (
        <>
          <p className="mt-3 font-medium whitespace-pre-line">{asking.question}</p>
          {asking.state === "answered" ? <AnswerView answer={asking.run.answer} /> : null}
          <RunId id={asking.run.runId} />
        </>
      ) : null}
    </section>
  );
}

function RunId({ id }: { id: string | null }) {
  return id === null ? null : (
    <p className="mt-1 text-sm">
      Run <code>{id}</code>
    </p>
  );
}

function room(left: number): string {
  if (left > NEAR_THE_LIMIT) {
    return "";
  }
  const characters = Math.abs(left) === 1 ? "character" : "characters";
  return `${String(Math.abs(left))} ${characters} ${left < 0 ? "too many" : "left"}`;
}
