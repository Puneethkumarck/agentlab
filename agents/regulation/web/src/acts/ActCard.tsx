import { isWebAddress } from "../shared/webAddress";
import type { Act } from "../shared/acts/actsShape";

const DATE = new Intl.DateTimeFormat("en-GB", { dateStyle: "long", timeZone: "UTC" });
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
          <time dateTime={act.version}>{DATE.format(new Date(act.version))}</time>
        </dd>
        <dt>Provisions</dt>
        <dd>{NUMBER.format(act.provisions)}</dd>
        <dt>Licence</dt>
        <dd>{act.licence}</dd>
        <dt>Origin</dt>
        <dd className="wrap-anywhere">
          {isWebAddress(act.origin) ? (
            <a className="underline" href={act.origin} rel="noreferrer">
              Official text of {act.shortName}
            </a>
          ) : (
            act.origin
          )}
        </dd>
      </dl>
    </li>
  );
}
