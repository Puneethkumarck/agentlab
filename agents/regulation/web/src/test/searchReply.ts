import { type Provision, searchShape, type Search } from "../search/searchShape";

export const foundProvision = (changes: Partial<Provision> = {}): Provision => ({
  address: "lantern:3(1)(a)",
  pinpoint: "Article 3(1), point (a), Lantern Regulation",
  articleTitle: "Duties of keepers",
  text: "test each paper lantern before its sale;",
  meaningRank: 1,
  wordRank: null,
  jurisdiction: "Lantern Islands",
  ...changes,
});

const secondProvision = foundProvision({
  address: "lantern:1",
  jurisdiction: "Bell Republic",
  pinpoint: "Article 1, Lantern Regulation",
  articleTitle: "Subject matter",
  text: "This Regulation lays down rules for the sale of paper lanterns.",
});

export const searchReply = (results: Provision[] = [foundProvision(), secondProvision]): Search =>
  searchShape.parse({ results });
