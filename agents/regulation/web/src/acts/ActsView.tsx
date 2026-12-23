import { useQuery } from "@tanstack/react-query";

import { type AgentFailure, type Failure, read } from "../shared/api/read";
import { ActCard } from "./ActCard";
import { type Acts, actsShape } from "./actsShape";

export function ActsView() {
  const acts = useQuery<Acts, AgentFailure>({
    queryKey: ["acts"],
    queryFn: () => read("/v1/acts", actsShape),
    // The acts change only when the agent restarts.
    staleTime: Infinity,
    retry: false,
    refetchOnMount: false,
    refetchOnReconnect: false,
    refetchOnWindowFocus: false,
  });

  return (
    <section aria-labelledby="acts-heading">
      <h2 id="acts-heading" className="text-xl font-semibold">
        Acts
      </h2>
      <output className="mt-1 block text-sm">{progress(acts.isPending, acts.data)}</output>
      {acts.error === null ? null : (
        <p role="alert" className="mt-2 border-l-4 border-red-700 pl-3 dark:border-red-400">
          {explain(acts.error.failure)}
        </p>
      )}
      {acts.data === undefined ? null : (
        <>
          {acts.data.acts.length === 0 ? null : (
            <ul className="mt-3 grid gap-3">
              {acts.data.acts.map((act) => (
                <ActCard key={act.key} act={act} />
              ))}
            </ul>
          )}
          <p className="mt-3 text-sm">{acts.data.notice}</p>
        </>
      )}
    </section>
  );
}

function progress(loading: boolean, held: Acts | undefined): string {
  if (loading) {
    return "Loading the acts…";
  }
  if (held === undefined) {
    return "";
  }
  return held.acts.length === 1 ? "1 act held" : `${String(held.acts.length)} acts held`;
}

function explain(failure: Failure): string {
  switch (failure.kind) {
    case "unreachable":
      return "The agent cannot be reached. Check that it is running, then reload the page.";
    case "refused":
      return failure.code === null
        ? "The acts could not be loaded. Reload the page to try again."
        : `The acts could not be loaded (${failure.code}). Reload the page to try again.`;
    case "notUnderstood":
      return "The page did not understand the agent. Reload the page, in case the agent has a newer version.";
  }
}
