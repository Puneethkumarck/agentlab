import { useMutation } from "@tanstack/react-query";
import { useRef, useState } from "react";

import { ActChoice } from "../shared/acts/ActChoice";
import { useActs } from "../shared/acts/useActs";
import { type AgentFailure, send } from "../shared/api/read";
import { untilTheLawsAreStored } from "../shared/api/untilTheLawsAreStored";
import { ErrorMessage } from "../shared/ErrorMessage";
import { problemWith } from "../shared/problemWith";
import { explainSearch } from "./explainSearch";
import { FoundProvision } from "./FoundProvision";
import { type Search, searchShape } from "./searchShape";

const LIMITS = { longest: 400, whenBlank: "Type some words to search for." };

type SearchRequest = { words: string; acts: string[]; givenUp: AbortSignal };

export function SearchView() {
  const acts = useActs();
  const box = useRef<HTMLInputElement>(null);
  const [words, setWords] = useState("");
  const [chosen, setChosen] = useState<string[]>([]);
  const [problem, setProblem] = useState<string | null>(null);
  const newest = useRef(new AbortController());
  const search = useMutation<Search, AgentFailure, SearchRequest>({
    mutationFn: ({ givenUp, ...request }) => send("/v1/searches", request, searchShape, givenUp),
    ...untilTheLawsAreStored,
  });

  function submit() {
    // Without this, a search that waits for the laws would go on beside the one that replaces it.
    newest.current.abort();
    const refusal = problemWith(words, LIMITS);
    setProblem(refusal);
    if (refusal === null) {
      newest.current = new AbortController();
      search.mutate({ words: words.trim(), acts: chosen, givenUp: newest.current.signal });
    } else {
      search.reset();
      box.current?.focus();
    }
  }

  function type(typed: string) {
    setWords(typed);
    if (problemWith(typed, LIMITS) === null) {
      setProblem(null);
    }
  }

  return (
    <section aria-labelledby="search-heading">
      <h2 id="search-heading" className="text-xl font-semibold">
        Search the provisions
      </h2>
      <p className="mt-1 text-sm">A search asks no model, so it costs nothing.</p>
      <form
        className="mt-3"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          submit();
        }}
      >
        <label htmlFor="search-words" className="font-medium">
          Words to search for
        </label>
        <input
          ref={box}
          id="search-words"
          type="search"
          autoComplete="off"
          className="mt-1 block w-full rounded border border-slate-500 px-3 py-2"
          value={words}
          aria-invalid={problem !== null}
          aria-describedby={problem === null ? undefined : "search-problem"}
          onChange={(event) => {
            type(event.target.value);
          }}
        />
        {problem === null ? null : <ErrorMessage id="search-problem" text={problem} />}
        {acts.data === undefined || acts.data.acts.length === 0 ? null : (
          <ActChoice acts={acts.data.acts} chosen={chosen} onChoose={setChosen} />
        )}
        <button
          type="submit"
          className="mt-3 rounded bg-blue-800 px-4 py-2 font-medium text-white dark:bg-blue-300 dark:text-slate-950"
        >
          Search
        </button>
      </form>
      <output className="mt-3 block text-sm">
        {search.isPending ? waiting(search.failureReason) : found(search.data)}
      </output>
      {search.error === null ? null : <ErrorMessage text={explainSearch(search.error.failure)} />}
      {search.data === undefined || search.data.results.length === 0 ? null : (
        <ol className="mt-3 grid gap-3">
          {search.data.results.map((provision) => (
            <FoundProvision key={provision.address} provision={provision} />
          ))}
        </ol>
      )}
    </section>
  );
}

function waiting(lastTry: AgentFailure | null): string {
  return lastTry === null ? "Searching…" : explainSearch(lastTry.failure);
}

function found(search: Search | undefined): string {
  switch (search?.results.length) {
    case undefined:
      return "";
    case 0:
      return "No provision found. Try other words, or more acts.";
    case 1:
      return "1 provision found";
    default:
      return `${String(search?.results.length)} provisions found`;
  }
}
