import { ActOrigin, ActVersion } from "../shared/acts/ActFacts";
import type { Act } from "../shared/acts/actsShape";

const NUMBER = new Intl.NumberFormat("en-GB");

export function ActCard({ act }: { act: Act }) {
  return (
    <li className="rounded-lg border border-slate-300 p-4 dark:border-slate-700">
      <h3 className="font-semibold">{act.title}</h3>
      <dl className="mt-2 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
        <dt>Short name</dt>
        <dd>{act.shortName}</dd>
        <dt>Identifier</dt>
        <dd>{act.identifier}</dd>
        <dt>Version</dt>
        <dd>
          <ActVersion version={act.version} />
        </dd>
        <dt>Provisions</dt>
        <dd>{NUMBER.format(act.provisions)}</dd>
        <dt>Licence</dt>
        <dd>{act.licence}</dd>
        <dt>Origin</dt>
        <dd className="wrap-anywhere">
          <ActOrigin origin={act.origin} shortName={act.shortName} />
        </dd>
      </dl>
    </li>
  );
}
