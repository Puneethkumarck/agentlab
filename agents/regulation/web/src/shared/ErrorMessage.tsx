import { WithCode } from "./WithCode";

export function ErrorMessage({ id, text }: { id?: string; text: string }) {
  return (
    <p id={id} role="alert" className="mt-2 border-l-4 border-red-700 pl-3 dark:border-red-400">
      <WithCode text={text} />
    </p>
  );
}
