# Design: search the provisions on the page

## Decisions

- **A search is a mutation** in TanStack Query: a person starts it, and only the newest one counts. A query would keep old searches and could send them again on its own. It costs nothing, so unlike a question it may be sent again while the laws are being stored.
- **One rule for waiting,** shared by the search and the list of acts: `AGL-REG-0203` is tried again after `Retry-After`, without end; every other failure is shown at once. A missing or unreadable `Retry-After` counts as 5 seconds, what the agent sends today.
- **Calls ignore the browser's idea of being offline.** TanStack Query holds calls back while the browser has no internet. The agent usually runs on the same machine and is reachable without any.
- **The acts move to `shared`,** because the search offers them as a choice and a feature may not import from another.
- **The words are checked on the page** for being blank or longer than 400 characters. Whether they are too long for the embedding model only the agent knows; its refusal gets a message.
- **An agent that is not ready** is brought about from outside. The launcher holds the advisory lock that another instance storing the acts would hold, in a database of its own. It starts one for each test that asks, over a small control address, so the tests stay independent of each other.

## Risks / Trade-offs

- The launcher repeats the number of the lock. When the agent's number changes, the held agent is ready at once and the browser test fails, since it never sees the page wait.
- The waiting has no end while the agent keeps answering `AGL-REG-0203`. The message stays visible, and each try costs nothing.
- A page in a hidden tab does not try again until it is shown, because TanStack Query rests while nobody looks. It goes on at once when the tab is shown, so a person never finds it stuck.
