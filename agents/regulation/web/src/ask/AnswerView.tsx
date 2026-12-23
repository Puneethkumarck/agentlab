import { ActOrigin, ActVersion } from "../shared/acts/ActFacts";
import type { Answered, Claim } from "./questionShape";

export function AnswerView({ answer }: Pick<Answered, "answer">) {
  return (
    <>
      <ol aria-label="Claims" className="mt-3 grid gap-3">
        {answer.claims.map((claim, place) => (
          // Two claims can be the same, and an answer never changes its order.
          // oxlint-disable-next-line react/no-array-index-key
          <ClaimBesideTheLaw key={place} claim={claim} />
        ))}
      </ol>
      <h3 id="acts-cited" className="mt-4 font-semibold">
        Acts cited
      </h3>
      <ul aria-labelledby="acts-cited" className="mt-1 text-sm">
        {answer.acts.map((act) => (
          <li key={act.key}>
            {act.shortName}, version of <ActVersion version={act.version} />,{" "}
            <ActOrigin origin={act.origin} shortName={act.shortName} />
          </li>
        ))}
      </ul>
      <p className="mt-3 text-sm">{answer.notice}</p>
    </>
  );
}

function ClaimBesideTheLaw({ claim }: { claim: Claim }) {
  return (
    <li className="grid gap-4 rounded-lg border border-slate-300 p-4 md:grid-cols-2 dark:border-slate-700">
      <p className="whitespace-pre-line">{claim.text}</p>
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
