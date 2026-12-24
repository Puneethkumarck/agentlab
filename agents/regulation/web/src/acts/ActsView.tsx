import { Fragment } from "react";

import type { Act, Acts, NotPresentAct } from "../shared/acts/actsShape";
import { useActs } from "../shared/acts/useActs";
import { explain } from "../shared/api/explain";
import type { AgentFailure } from "../shared/api/read";
import { ErrorMessage } from "../shared/ErrorMessage";
import { ActCard, NotPresentCard } from "./ActCard";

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
      {byJurisdiction(acts.data?.acts ?? []).map(([jurisdiction, itsActs]) => (
        <Fragment key={jurisdiction}>
          <h3 className="mt-4 font-semibold">{jurisdiction}</h3>
          <ul className="mt-2 grid gap-3">
            {itsActs.map((act) => (
              <ActCard key={act.key} act={act} />
            ))}
          </ul>
        </Fragment>
      ))}
      <NotPresent acts={acts.data?.notPresent ?? []} />
    </section>
  );
}

function NotPresent({ acts }: { acts: NotPresentAct[] }) {
  return acts.length === 0 ? null : (
    <>
      <h3 className="mt-4 font-semibold">Not present here</h3>
      <p className="mt-1 text-sm">
        These acts may not be passed on, and their files are not on the agent&apos;s machine. No
        answer uses them.
      </p>
      <ul className="mt-2 grid gap-3">
        {acts.map((act) => (
          <NotPresentCard key={act.key} act={act} />
        ))}
      </ul>
    </>
  );
}

function byJurisdiction(acts: Act[]) {
  return [...Map.groupBy(acts, (act) => act.jurisdiction)];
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
