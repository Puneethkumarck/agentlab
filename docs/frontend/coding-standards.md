# Front-end coding standards

Status: draft. A tool named here becomes a rule once it has passed the trial of ADR-0006 of the regulation assistant.

These rules cover every web page in this repository. They are committed here, not kept as Claude artifacts like the base standards, so that worktrees and CI can read them. An ADR wins over this page. Where a rule and a check disagree, the check is what holds.

## Stack

| Need | Choice | Why |
| --- | --- | --- |
| UI | React 19, function components | [React's guide](https://react.dev/learn/build-a-react-app-from-scratch) names Vite for an app built without a framework |
| Language | TypeScript 7, `strict` | |
| Build | Vite 8 | |
| Memoization | React Compiler | [Stable, and recommended for new code](https://react.dev/learn/react-compiler/introduction) |
| Calls to the agent | TanStack Query | |
| Checking replies | Zod | |
| Styles | Tailwind 4 | |
| Lint, format, unused code | Oxlint with [type-aware rules](https://oxc.rs/docs/guide/usage/linter/type-aware.html), Oxfmt, Knip | |
| Runtime and packages | Node 26 LTS, pnpm 12 | |

Add a library only when a ticket needs it, and say in the pull request what it replaces.

## Structure

- A page lives in `agents/<agent>/web`. Its source is grouped by what the user does (`ask`, `search`, `acts`), not by kind of file.
- A feature never imports from another feature. What two of them need moves to `shared`.
- Only `shared/api` calls `fetch`. Components get typed results.
- Names come from the agent's `CONTEXT.md`: a claim is a `Claim`, not a `Statement`.

## TypeScript

- No `any`, no non-null `!`, and no `as` except `as const`. A value from outside is `unknown` until a Zod schema has read it.
- Types of replies are inferred from their schemas, never written a second time.
- States that exclude each other are a union with a tag, not several booleans. A `switch` over one covers every case.

## React

- Work out during rendering what can be worked out. An effect is only for something outside React.
- For new code, leave memoization to the compiler. Use `useMemo` or `useCallback` only for precise control, with a comment that says why.
- Data from the agent stays in TanStack Query and is never copied into state.

## Calls to the agent

- **A call that costs money is a mutation with `retry: false`.** Queries [are retried and fetched again by default](https://tanstack.com/query/latest/docs/framework/react/guides/important-defaults), which would pay twice.
- Every query states its `staleTime`, `retry` and refetch options.
- Only a reply that is known to cost nothing is retried without a click, after the time in `Retry-After`.
- Every error code the agent can send has a message that says what to do. An unknown code gets a general message and shows the code.

## Safety

- Text from a model, a law or a user is shown as text. `dangerouslySetInnerHTML` is forbidden.
- A link from a reply is shown only when it starts with `https://` or `http://`, and opens with `rel="noreferrer"`.
- Questions and answers go into no URL, browser storage, console or outside service.
- No scripts, fonts or images from other sites, and no inline script: the content security policy blocks them.
- Dependencies are pinned by the lockfile. pnpm [runs no install scripts and waits a day before it takes a new version](https://pnpm.io/supply-chain-security) by default; neither is switched off.

## Accessibility

The target is WCAG 2.2 AA.

- Use the native element first: `button`, `label`, `fieldset`, `details`. Use ARIA only where HTML has nothing.
- Everything works with the keyboard, and the focus is always visible.
- Waiting, results and errors are announced through a live region.
- Colour is never the only sign. The page follows the system's light or dark setting and its reduced-motion setting, and works at 320 pixels wide.
