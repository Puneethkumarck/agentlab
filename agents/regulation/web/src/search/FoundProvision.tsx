import type { Provision } from "./searchShape";

export function FoundProvision({ provision }: { provision: Provision }) {
  return (
    <li className="rounded-lg border border-slate-300 p-4 dark:border-slate-700">
      <h3 className="font-semibold">{provision.pinpoint}</h3>
      <p className="text-sm">{provision.jurisdiction}</p>
      <p className="text-sm">{provision.articleTitle}</p>
      <p className="mt-2 whitespace-pre-line">{provision.text}</p>
    </li>
  );
}
