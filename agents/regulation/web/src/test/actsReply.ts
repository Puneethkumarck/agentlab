import { actsShape, type Act, type Acts, type NotPresentAct } from "../shared/acts/actsShape";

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
  local: false,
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

export const chimeAct: NotPresentAct = {
  key: "chime",
  shortName: "Chime Charter",
  title: "Charter on wind chimes",
  identifier: "TEST-CHIME",
  version: "2026-01-31",
  origin: "https://example.org/chime",
  licence: "Personal copy only",
  jurisdiction: "Chime Harbour",
};

export const actsReply = (
  acts: Act[] = [lanternAct(), bellAct],
  notPresent: NotPresentAct[] = [],
): Acts => actsShape.parse({ acts, notPresent, notice: "Only the official text counts." });
