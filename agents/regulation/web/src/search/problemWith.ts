const LONGEST = 400;

/** Says what keeps the agent from reading the words, or null when nothing on the page can tell. */
export function problemWith(words: string): string | null {
  const { length } = words.trim();
  if (length === 0) {
    return "Type some words to search for.";
  }
  return length > LONGEST
    ? `Use at most ${String(LONGEST)} characters. These are ${String(length)}.`
    : null;
}
