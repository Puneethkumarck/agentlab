import type { Acts } from "../shared/acts/actsShape";
import { useActs } from "../shared/acts/useActs";
import { explain } from "../shared/api/explain";
import type { AgentFailure } from "../shared/api/read";
import { ErrorMessage } from "../shared/ErrorMessage";
import { ActCard } from "./ActCard";

const FAILED = ["The acts could not be loaded", "reload the page"] as const;

export function ActsView() {
  const acts = useActs();

  return (
    <section aria-labelledby="acts-heading">
      <h2 id="acts-heading" className="text-xl font-semibold">
        Acts
      </h2>
      <output className="mt-1 block text-sm">
        {acts.isPending ? waiting(acts.failureReason) : held(acts.data)}
      </output>
      {acts.error === null ? null : <ErrorMessage text={explain(acts.error.failure, ...FAILED)} />}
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

function waiting(lastTry: AgentFailure | null): string {
  return lastTry === null ? "Loading the acts…" : explain(lastTry.failure, ...FAILED);
}

function held(acts: Acts | undefined): string {
  if (acts === undefined) {
    return "";
  }
  return acts.acts.length === 1 ? "1 act held" : `${String(acts.acts.length)} acts held`;
}
