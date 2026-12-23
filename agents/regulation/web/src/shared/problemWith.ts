/** What the agent accepts, and what to say when there is nothing to send. */
export type Limits = { longest: number; whenBlank: string };

const NUMBER = new Intl.NumberFormat("en-GB");

/** Says what keeps the agent from reading a text, or null when nothing on the page can tell. */
export function problemWith(text: string, { longest, whenBlank }: Limits): string | null {
  const { length } = text.trim();
  if (length === 0) {
    return whenBlank;
  }
  return length > longest ? `Use at most ${NUMBER.format(longest)} characters.` : null;
}
