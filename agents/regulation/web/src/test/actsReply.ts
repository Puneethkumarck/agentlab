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
  ...changes,
});

const bellAct = lanternAct({
  key: "bell",
  shortName: "Bell Act",
  title: "Act on bells",
  origin: "https://example.org/bell",
});

export const actsReply = (acts: Act[] = [lanternAct(), bellAct]): Acts =>
  actsShape.parse({ acts, notice: "Only the official text counts." });
