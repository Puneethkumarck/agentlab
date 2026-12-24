import { ActNotice, ActOrigin, ActVersion } from "../shared/acts/ActFacts";
import type { Answered, Claim } from "./runShape";

export function AnswerView({ answer }: Pick<Answered, "answer">) {
  return (
    <>
      <ol aria-label="Claims" className="mt-3 grid gap-3">
        {numbered(answer.claims).map(({ number, claim }) => (
          <ClaimBesideTheLaw key={number} claim={claim} />
        ))}
      </ol>
      <h4 id="acts-cited" className="mt-4 font-semibold">
        Acts cited
      </h4>
      <ul aria-labelledby="acts-cited" className="mt-1 grid gap-2 text-sm">
        {answer.acts.map((act) => (
          <li key={act.key}>
            {act.shortName} ({act.jurisdiction}), version of <ActVersion version={act.version} />,{" "}
            <ActOrigin origin={act.origin} shortName={act.shortName} />
            <ActNotice notice={act.notice} missingAmendments={act.missingAmendments} />
          </li>
        ))}
      </ul>
      <p className="mt-3 text-sm">{answer.notice}</p>
    </>
  );
}

/** Two claims can be the same, so only their place in the answer, which never changes, tells them apart. */
function numbered(claims: Claim[]) {
  return claims.map((claim, place) => ({ number: place + 1, claim }));
}

function ClaimBesideTheLaw({ claim }: { claim: Claim }) {
  return (
    <li className="grid gap-4 rounded-lg border border-slate-300 p-4 md:grid-cols-2 dark:border-slate-700">
      <div>
        <p className="whitespace-pre-line">{claim.text}</p>
        <p className="mt-2 text-sm">
          {claim.jurisdictions.length === 1 ? "Jurisdiction" : "Jurisdictions"}:{" "}
          {claim.jurisdictions.join(", ")}
        </p>
      </div>
      <ul aria-label="Provisions cited" className="grid content-start gap-3 text-sm">
        {claim.citations.map((citation) => (
          <li
            key={citation.address}
            className="border-l-4 border-blue-700 pl-3 dark:border-blue-400"
          >
            <p className="font-semibold">{citation.pinpoint}</p>
            <p className="whitespace-pre-line">{citation.text}</p>
          </li>
        ))}
      </ul>
    </li>
  );
}
