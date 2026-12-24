import { actsShape, type Act, type Acts } from "../shared/acts/actsShape";

export const lanternAct = (changes: Partial<Act> = {}): Act => ({
  key: "lantern",
  shortName: "Lantern Regulation",
  title: "Regulation on lanterns",
  identifier: "02024R0001",
  version: "2024-01-09",
  origin: "https://example.org/lantern",
  licence: "CC BY 4.0",
  provisions: 1234,
  jurisdiction: "Lantern Islands",
  notice: "Only the official text of the lantern act counts.",
  missingAmendments: ["Act No. 7 of 2026"],
  ...changes,
});

export const bellAct = lanternAct({
  key: "bell",
  shortName: "Bell Act",
  title: "Act on bells",
  origin: "https://example.org/bell",
  jurisdiction: "Bell Republic",
  notice: "The bell act is shown as adopted.",
  missingAmendments: [],
});

export const actsReply = (acts: Act[] = [lanternAct(), bellAct]): Acts =>
  actsShape.parse({ acts, notice: "Only the official text counts." });
