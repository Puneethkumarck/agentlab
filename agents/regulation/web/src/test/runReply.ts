import {
  type Answered,
  type Claim,
  type Ended,
  endedShape,
  type Run,
  runShape,
} from "../ask/runShape";

export const RUN_ID = "0b9f4f9e-52a5-4d0c-9d3e-0f6f1c9a7b11";

export const claim = (changes: Partial<Claim> = {}): Claim => ({
  text: "A keeper tests each paper lantern before its sale.",
  citations: [
    {
      address: "lantern:3(1)(a)",
      pinpoint: "Lantern Regulation Art. 3(1)(a)",
      text: "test each paper lantern before its sale;",
    },
    {
      address: "lantern:4(1)",
      pinpoint: "Lantern Regulation Art. 4(1)",
      text: "A keeper that infringes Article 3(1) shall pay a fine.",
    },
  ],
  ...changes,
});

const secondClaim = claim({
  text: "The fine is EUR 100.",
  citations: [
    { address: "bell:9", pinpoint: "Bell Act s. 9", text: "The fine for a bell is EUR 100." },
  ],
});

export const answeredReply = (changes: Partial<Answered["answer"]> = {}): Run =>
  runShape.parse({
    outcome: "ANSWERED",
    errorCode: null,
    runId: RUN_ID,
    answer: {
      claims: [claim(), secondClaim],
      acts: [
        {
          key: "lantern",
          shortName: "Lantern Regulation",
          version: "2026-01-31",
          origin: "https://example.org/lantern",
        },
      ],
      notice: "This is not legal advice.",
      ...changes,
    },
    missingPart: null,
    outsideAct: null,
  });

export const endedReply = (
  outcome: string,
  errorCode: string,
  changes: Partial<Pick<Ended, "missingPart" | "outsideAct">> = {},
): Ended =>
  endedShape.parse({
    outcome,
    errorCode,
    runId: RUN_ID,
    answer: null,
    missingPart: null,
    outsideAct: null,
    ...changes,
  });
