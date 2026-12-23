const USUAL_SECONDS = 5;

/** Reads `Retry-After`. The agent sends whole seconds; anything else counts as its usual time. */
export function secondsUntilRetry(header: string | null): number {
  return header !== null && /^\d{1,4}$/.test(header) ? Math.max(1, Number(header)) : USUAL_SECONDS;
}
