# Design

## Context

The module's ADR-0003 decides GitHub's official MCP server, read-only, with an allowlist and our own check of the repository. Facts below come from calls to server 2.4.1 on 2026-12-19, with a token that reads this repository only.

- `github-mcp-server http --read-only --tools …` serves streamable HTTP and takes the token from each request's `Authorization` header, so the server holds none. It sends no session ID. Without a token it answers HTTP 401; with a wrong one, HTTP 200 and an error result.
- The token does not keep the agent inside the repository: the server read a file of another, public repository.
- `search_code` takes the repository only inside its query. A second `repo:` in the query returned another repository's code.
- `get_file_contents` takes `ref`, which may name a pull request's head, and `sha`, which wins over `ref`.
- A folder listing with all fields holds a download address with a temporary token for each file. `fields` leaves it out.
- A missing path is an error result, or a normal result that starts with "Resolved potential matches" and names similar paths.
- A file comes as an embedded resource whose URI holds the commit. A binary file comes as a blob.
- Search results come from an index that may be some commits behind `main`.

## Goals / Non-Goals

**Goals:** a real answer from code and docs, with limits in code and not in the prompt; a stand-in later tickets reuse.

**Non-Goals:** issues, pull requests and CI runs (#143); thread context (#144); a reply for each cause of failure, the secrets check and the tests of every stop path (#145); evals (#147); recorded model replies (#154).

## Decisions

**D1. The model sees GitHub's tools, from a committed copy of their definitions.** The definitions of the two tools, as 2.4.1 gives them, are a resource of the module. ADR-0003 takes GitHub's tools over our own, so it wins over AG-T1. A copy means the agent starts without the server, a changed server cannot change what the model is told, and the cached prompt prefix stays the same. A test ties the copy's version to the image's tag. The tools are named `github_…` for the model (AG-T10), and the parameters our code sets are taken out of their schemas (AG-T4).

**D2. Each call is checked, then rebuilt.** The model's arguments never go to the server as they are. The domain reads the few it knows (`path`, or `query` and `page`) and refuses a call that names another repository, another ref or a commit. The adapter then sets owner, repository, `refs/heads/main`, `fields` and the page size itself. A query with a `repo:`, `org:`, `user:` or `enterprise:` qualifier is refused, and any search result of another repository is dropped, so the guarantee does not rest on reading the query right. A path with a `..` segment is refused too.

**D3. Our own adapter around the MCP SDK's client, behind a domain port.** The client connects on first use, and again after a failed attempt. It is one client for the life of the agent. Spring AI's MCP client starter would expose the server's tools to the model unchecked, and connects at startup. Reads are repeated twice on a transport failure.

**D4. Sources are files and folders read in the run.** Each read gets a number, and its link is built by code from the commit the server returned (a folder: `main`). Search results are leads and cannot be cited. The model gives source numbers; code writes the links.

**D5. Checks before posting.** An answer needs a plain part and at least one source number that exists, at most 180 words (the prompt asks for about 120), no web address other than that of a source read in the run, and nothing that notifies a channel, a group or a person. A not-found answer names what is missing and nothing else. One failed check gives one repair, through the platform's final-answer loop. Posting also escapes `&`, `<` and `>` in everything the model wrote and switches link previews off, so Slack's own syntax cannot come through.

**D6. Code says when an answer is an old plan.** When every cited source lies under the folder of archived change records (a setting), the reply gets a fixed line. The prompt asks for current files first.

**D7. The size cap follows from the token budget.** Every result is sent again on each later step and counts each time. With one result a step, nine results are sent 45 times in a run of 10 steps. 200,000 tokens less about 20,000 for the prompt and the tools leaves 4,000 tokens for each, about 12,000 characters. A cut result says so and how many characters the file has.

**D8. The trace gets its sources in the agent.** The run's observation is current while the run goes on, so the engine adds the paths of its sources to it. `platform-core` stays as it is.

**D9. A run without an answer.** A stop, a refusal, an answer that stays invalid and an unavailable model all end in one fixed reply, and the log holds the run's ID and code. #145 gives each cause its own words.

**Threat note (AG-G2, AG-G10).** The agent holds private data (the repository) and reads untrusted text (files, questions). Its one way out is the reply in the thread where it was asked, whose readers were invited by the owner. Tool calls go to GitHub alone, links go only to what was read, and link previews are off, so text in a file cannot make the agent send data to an address. Injected text can still make an answer wrong; #145 and the evals test that.

## Risks / Trade-offs

- [The part of a file after 12,000 characters cannot be read: the server has no range] → search returns the matching passages of the whole file; the evals (#147) show whether the cap is right.
- [The stand-in can differ from the real server] → its shapes are taken from the calls above, and the adapter is tried once by hand against the real server. Live questions are part of #154.
- [No eval covers the prompt yet] → #147.
