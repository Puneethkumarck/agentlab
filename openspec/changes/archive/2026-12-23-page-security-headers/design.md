# Design: the page is closed to other sites

## Context

ADR-0006 asks for a content security policy that allows only the page's own files and forbids framing. Spring Security is not on the class path.

## Decisions

- **One filter of our own, not Spring Security.** The agent has no login, and Spring Security would bring sessions, a login page and rules for every endpoint for the sake of four headers. The filter runs before every other one and also when the servlet container builds an error page.
- **The policy starts from nothing:** `default-src 'none'`, then scripts, styles, images and requests from the agent itself. `form-action 'none'`, because a form sent by the browser itself would put a question into the address bar; the page sends questions from its own code. `base-uri 'none'` and `frame-ancestors 'none'`.
- **`X-Frame-Options: DENY` beside `frame-ancestors`** for browsers that do not know the latter. `X-Content-Type-Options: nosniff` and `Referrer-Policy: no-referrer`.
- **Every reply gets the same headers,** the health endpoint's too. Telling replies apart would be a list to forget something on; a program that reads JSON ignores them.
- **Questions from other sites** are stopped by what is there: the API accepts JSON only, a browser asks before it sends JSON to another site, and the agent never agrees. A test keeps it that way.

## Risks / Trade-offs

- A request so malformed that the container refuses it before any filter gets the container's own error page → it holds nothing from the agent.
- A site whose name is made to point at the person's own machine counts as the same site for the browser (DNS rebinding) → named in the threat model as a known limit; the agent has no login that would stop it either.
