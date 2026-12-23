const EXPLAINED_AT =
  "https://github.com/Puneethkumarck/agentlab/blob/main/agents/regulation/ERRORS.md";
const CODE = /AGL-REG-\d{4}/;

/** Shows a sentence of the page and links the first code in it; what follows may be a reply's text. */
export function WithCode({ text }: { text: string }) {
  const found = CODE.exec(text);
  if (found === null) {
    return text;
  }
  const [code] = found;
  return (
    <>
      {text.slice(0, found.index)}
      <a
        className="underline"
        href={`${EXPLAINED_AT}#${code.toLowerCase()}`}
        // Leaving the page would lose the question, and an answer that was paid for.
        target="_blank"
        rel="noreferrer"
        aria-label={`${code}, explained in a new tab`}
      >
        {code}
      </a>
      {text.slice(found.index + code.length)}
    </>
  );
}
