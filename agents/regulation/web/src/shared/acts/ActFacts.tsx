import { isWebAddress } from "../webAddress";
import type { Act } from "./actsShape";

const DATE = new Intl.DateTimeFormat("en-GB", { dateStyle: "long", timeZone: "UTC" });

export function ActVersion({ version }: Pick<Act, "version">) {
  return <time dateTime={version}>{DATE.format(new Date(version))}</time>;
}

export function ActOrigin({ origin, shortName }: Pick<Act, "origin" | "shortName">) {
  return isWebAddress(origin) ? (
    <a className="underline" href={origin} rel="noreferrer">
      Official text of {shortName}
    </a>
  ) : (
    <span>{origin}</span>
  );
}
