import { isWebAddress } from "../webAddress";
import type { Act } from "./actsShape";

const DATE = new Intl.DateTimeFormat("en-GB", { dateStyle: "long", timeZone: "UTC" });

export function ActVersion({ version }: Pick<Act, "version">) {
  return <time dateTime={version}>{DATE.format(new Date(version))}</time>;
}

export function ActNotice({
  notice,
  missingAmendments,
}: Pick<Act, "notice" | "missingAmendments">) {
  return (
    <>
      {missingAmendments.length === 0 ? null : (
        <p>Later amendments missing from this text: {missingAmendments.join("; ")}</p>
      )}
      <p>{notice}</p>
    </>
  );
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
