# Front-end testing standards

The rules for the code itself are in the [coding standards](coding-standards.md).

Tests are written first and committed before the code that makes them pass. No test calls a paid API.

## Tiers

| Tier | Runs in | Covers | Gate |
| --- | --- | --- | --- |
| Unit | Vitest on Node | Functions without a page: schemas, messages, formatting | `make fast` |
| Component | Vitest Browser Mode in Chromium, with MSW | One feature: what the user sees and does, every state and error | `make check` |
| Integration | Playwright against the real agent | The page and the agent together | `make check` |

Vitest's guide [recommends Browser Mode for components](https://vitest.dev/guide/browser/component-testing), because simulated pages miss real faults. So there is no jsdom. Test at the lowest tier that can show the fault.

## Writing a test

- Test what the user sees, not state, hooks or class names.
- Find elements [by role, label or text](https://playwright.dev/docs/best-practices). A test ID is the last resort. CSS and XPath selectors are forbidden.
- Use assertions that wait. Fixed waits are forbidden.
- Name a test after the behaviour. Keep the given, when and then parts apart, with one action in when.
- Each test sets up its own data and passes alone and in any order.
- Replies in tests come from builders that the Zod schemas have read, so a made-up reply cannot have a shape the schema refuses.
- No snapshots of markup.
- A request without a prepared reply fails a component test. The shared setup records such requests and checks after each test that there were none. MSW's `onUnhandledFrame: 'error'` alone only answers with a 500, which a test can miss.

## Integration tests

- They start the real agent with a real Postgres in a container and a scripted model. MSW and Playwright's `route` are forbidden here.
- The command that starts the agent removes the provider keys (`env -u`), and the agent's stand-in refuses to start when it finds one. Playwright's `env` setting only adds to its own environment and removes nothing. The run also fails when the scripted model was not asked, since then something else answered.
- The agent takes a free port and prints it, and Playwright waits for that line. So two runs never clash.
- They load the page as the agent serves it, from the built files, not from Vite's server.
- The agent's stand-in scripts the model and picks the database, the port and the acts. It adds no bean and changes no web setting, so the headers and the page are the agent's own.
- They cover at least:
  1. A question with its answer, citations and acts
  2. A question that is not found
  3. A search and the list of acts
  4. The laws still loading, then ready
  5. An unavailable model
  6. A second click while a question runs, which sends nothing
  7. The headers of the content security policy, and no blocked file
- Every reply they receive passes the page's Zod schema in its strict form, which also refuses fields the page does not know. This shows that the two sides agree on the replies these tests cause, and no more.

## Error codes

A unit test reads the agent's `ERRORS.md` and fails when a code has no message on the page.

## Accessibility

- Every view and every state it can show is checked with axe for the WCAG A and AA rules, in light and dark.
- Automated checks [find only some problems](https://playwright.dev/docs/accessibility-testing). So one integration test asks a question with the keyboard alone, and a person reads the page with a screen reader before the first release.

## Paid calls

A test of a call that costs money counts the requests: one click is one request, also after an error, a lost connection, a reload and a return to the tab.

## Stability

- Tests are not retried in the gates. A test that sometimes fails is fixed or removed.
- A failed integration test leaves a trace and a screenshot in the build folder. They hold made-up questions only.
