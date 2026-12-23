import type { Act } from "../shared/acts/actsShape";

type Choice = {
  acts: Act[];
  chosen: string[];
  onChoose: (chosen: string[]) => void;
};

export function ActChoice({ acts, chosen, onChoose }: Choice) {
  return (
    <fieldset className="mt-3">
      <legend className="font-medium">Acts</legend>
      <p className="text-sm">Choose none to use them all.</p>
      <div className="mt-1 flex flex-wrap gap-x-6 gap-y-2">
        {acts.map(({ key, shortName }) => (
          <label key={key} className="flex min-h-6 items-center gap-2">
            <input
              type="checkbox"
              className="size-4"
              checked={chosen.includes(key)}
              onChange={(event) => {
                onChoose(
                  event.target.checked ? [...chosen, key] : chosen.filter((other) => other !== key),
                );
              }}
            />
            {shortName}
          </label>
        ))}
      </div>
    </fieldset>
  );
}
