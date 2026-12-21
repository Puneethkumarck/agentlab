# How an answer is made

How the [team Slack agent](../README.md) looks a question up in GitHub, and what an answer may hold.

## How a question is answered

1. For a question in a thread, `SlackChannelAdapter` reads the messages before it from Slack, each time anew. `ThreadExcerpt` numbers the people, marks the agent's own replies as `you`, and cuts a long thread to its first message and the newest ones. Its messages are not stored or logged, and the recorded history of a run holds a note in their place. The IDs of people do not go to the model. When the thread cannot be read, the reply asks for a new message: an answer without it would be a guess.
2. `ToolLoopAnswerAdapter` runs the platform's tool loop on `claude-opus-5-5`, with the run's budget, the input and output guards and one trace. The run in the trace holds the cost, the steps, the paths of the sources (`agentlab.run.sources`) and the kind of the answer (`agentlab.run.answer_kind`).
3. The model has nine of GitHub's tools and `final_answer`, ten in all, the most the standards allow. `RepositoryLookup` checks the calls for files and code, `ProjectLookup` those for issues, pull requests and CI runs. They refuse another repository, ref or commit, and methods we do not offer. `GitHubMcpAdapter` and `GitHubProjectAdapter` then build the real call for the configured repository.
4. Each file or folder read gets a source number, and so does each issue, pull request, CI run or job in a result. Code search results have none: they are leads, from an index that may be some commits behind.
5. When fewer than four more steps fit into the limits of steps, tokens and time, `FinishNoticeAdvisor` adds a message that tells the model to finish: with the whole answer, or with "not found" and the missing part. The first message allows one more round of look-ups when three steps fit, for the look-ups, the answer and one repair. A first message that comes later, and every further one, allows none. Such a "not found" says that the run ended before the model could look the part up. The prompt also names the number of steps. When the model goes on looking things up all the same, the run ends at its limit and only the fixed reply is posted.
6. `AnswerValidator` checks the answer: its kind, its parts, at most 300 words (the prompt asks for about 120) and at most 25 in a sentence, source numbers that exist, no link to anything that was not read, and nothing that notifies people. An invalid answer gets one repair. A sentence of up to 30 words, and a missing part of up to 240 characters instead of 200, are accepted: a repair costs a step, and near the limit it can cost the answer.
7. `ReplyWriter` and `SlackText` build the reply. Code writes the links, escapes Slack's syntax in what the model wrote, and adds a line when every source is an old plan.

**What the details hold.** The model gives each answer one of four kinds, by what the question mainly asks for:

| Kind | Example | Details |
| --- | --- | --- |
| `status` | Is the news desk done? | What is done, in progress and blocked, with the issues |
| `problem` | Why is main red? | What failed, its effect, the next step, the run |
| `code` | Where is the token limit set? | File, setting and value, then the reason |
| `explanation` | How does the eval work? | A short explanation without names of files, classes, methods or settings |

When the kind is unclear, it is an explanation. What the person asks for wins: "explain simply" leaves the names from the code out, "give me the code details" puts them in. The agent does not guess who asks. Code checks that a kind is given, and the prompt does the rest. A not-found answer has no kind.

**Tables.** When an answer gives the status of three or more things, or compares them, by the same fields, the model may add a table. It gives column names and rows of plain text, and `SlackBlocks` builds Slack's table from them. A table has 2 to 4 columns, 3 to 10 rows and at most 80 words and 1,000 characters, which do not count toward the 300 words of the text. Its cells get the same checks for links and mentions as the text. The message also holds everything as text, with one line per row, for notifications and screen readers. When Slack refuses the table, that text is posted instead, with a warning in the log.

**Diagrams.** When an answer explains a flow, or how parts connect, the model may add a diagram: names of boxes, and arrows between them. `DiagramValidator` allows 2 to 8 boxes with names of at most 30 characters, and 1 to 10 arrows with labels of at most 20. `PngDiagramAdapter` draws it with Java's own graphics and loads nothing. Once the answer is posted and recorded, `DiagramPoster` uploads the PNG to the same thread, with a description for screen readers that names every arrow. It tries once. When that fails, the answer stays, and the log has one warning with Slack's reason, such as `missing_scope` when the app lacks `files:write` ([ADR-0007](adr/0007-a-picture-follows-the-answer-in-the-same-thread.md)).

**How an answer is written.** The prompt asks for the writing rules of ASD-STE100 Simplified Technical English, so that people who do not read code, or whose first language is not English, can follow it. It is the style of that standard, not certified STE: its dictionary of approved words is not used. Code moves what comes after the third sentence of the plain part to the start of the details, without another step. It checks the length of a sentence in the plain part and the details: the prompt asks for at most 25 words, and one of more than 30 is sent back. Text in backticks counts as one word, and each list item as a sentence (`Sentences`, which the evals use too). The prompt alone asks for the rest: at most 20 words in an instruction, the active voice, common words, and the same rules for what a not-found answer says is missing. Short sentences need more words for the same facts, so an answer of the same length holds fewer details.

**Language.** An answer is in the language of its question, also a "not found". Names from the code stay as they are. The prompt asks for it, and no list of languages limits it. Code counts sentences and words in other scripts too: marks such as `。`, `।` and `؟` end a sentence, and two Chinese or Japanese signs, or five Thai ones, count as a word. The fixed replies that code writes without the model (a limit, an outage with "What is missing:", the daily cap, the note on an old plan) and the words "Sources" and "Diagram" stay in English. A diagram whose letters the font lacks, such as Chinese, Hindi or Kannada in the container, is not posted, with a warning in the log.

**"Why" questions.** The model looks for the problem or the decision behind a thing: in the README and the decision records of that part, then once in issues and once in pull requests. When no reason is recorded, the answer says so.

**Size of a result.** Each result is sent again on every later step, so the tokens of a run grow much faster than its steps: ten steps of a real question took 122,000. 10,000 characters are about 3,500 tokens. With one such result in every step, 16 steps use about 530,000 of the 800,000 tokens. Several results in one step use more, and then the tokens can end a run before the steps do. Long comments on a page are shortened, items that do not fit are named, a log keeps its end, and the model is told. It cannot read past the cut of a file, but a search finds passages further down.

**When a job has no log.** GitHub has none for a job that never started, for example while billing is blocked, and its MCP server does not say why. The model is told that the reason cannot be seen, and to say so instead of blaming the code.

**What it can reach.** It holds private data, the repository, and reads text anyone may have written. It sends data out only as a reply, and a picture after it, in the thread where it was asked. Tool calls go to GitHub alone, links go only to what was read, Slack makes no links of its own (`parse: none`), and link previews are off.

### GitHub's MCP server

Docker compose runs GitHub's official server ([ADR-0003](adr/0003-github-through-githubs-mcp-server.md)) read-only, with nine tools, pinned by version and digest. It holds no token and has no host port: the agent sends the token with each request.

The model sees a copy of the nine definitions, `src/main/resources/github-tools/v2.4.1.json`, less the parameters our code sets and the methods we do not offer. `actions_get` is left out: listing the jobs of a run by its ID tells the same, and that tool also hands out temporary download addresses. For a new server version, save the `name`, `description` and `inputSchema` of the nine tools from its `tools/list` under the new version, change `SERVER_VERSION` in `GitHubToolDefinitions` and the image in `compose.yaml` together, and compare the results with what `StandInGitHub` gives. A test fails while the versions differ.

Issues are searched through `search_pull_requests`, with `is:issue -is:pr` in front of the query, because `search_issues` finds almost nothing by words ([report](../../../docs/upstream/github-mcp-server-semantic-issue-search.md)). That rests on how version 2.4.1 is written, so search for a word you know is in an issue when you change the version.
