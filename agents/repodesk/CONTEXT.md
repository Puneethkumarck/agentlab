# Team Slack agent

Agent 3 answers the questions a team asks in Slack from what its GitHub repository holds, in the thread where each was asked, and links every claim to where it came from. It only answers: it never changes anything in GitHub.

## Language

**Channel**:
A Slack channel the agent has been invited to. It reads every message there, and anyone in it may ask.
_Avoid_: room, group

**Thread**:
A Slack message and the replies under it, written by any number of people. Slack holds it; the agent reads it afresh for each answer and keeps no copy.
_Avoid_: session (one user's runs, with stored memory), conversation, chat

**Question**:
A message the agent takes as asking it for something the repository can answer, whether or not it mentions the agent. Each question it looks up gets its own run.
_Avoid_: query, prompt, request

**Screening**:
The decision, made for every message a person writes in a channel, whether to answer it, make an offer or ignore it. A message that mentions the agent is not screened: it is answered, as long as the daily cap allows.
_Avoid_: triage (a label on our issues), filter, routing

**Offer**:
The emoji reaction the agent adds to a message when it is not sure the message is a question for it. It looks the answer up only if someone adds the same reaction within 24 hours.
_Avoid_: suggestion, prompt, confirmation

**Delivery**:
The agent's record of one message event from Slack: its IDs and how far the work on it got, never its text. When Slack sends the same message again, the record is there already and nothing more happens.
_Avoid_: message (Slack's, with its text), event, job

**Answer**:
The agent's one reply in the thread to a question: a short part in plain words that anyone in the thread can follow, then the details that fit its answer kind, sometimes with a table, then links to its sources. A diagram may follow it as a picture. When the sources cannot answer, or the run ends before the agent could look the missing part up, it is a plain "not found" that says so.
_Avoid_: response, report (a research term), digest (a news desk term)

**Answer kind**:
What a question mainly asks for: a status, a problem, the code or an explanation. It decides what the details of the answer hold. It follows from the question, never from who asks.
_Avoid_: persona, role, audience, question type

**Diagram**:
Boxes and arrows that show a flow, or how parts connect. It follows an answer as a picture in the same thread, and the answer makes sense without it.
_Avoid_: chart, graph, figure

**Source**:
One thing in the repository or its GitHub project that a run read: a file, a folder, an issue, a pull request, a CI run or an eval result.
_Avoid_: document, reference, tool result

**Daily cap**:
The most the agent may spend on model calls in one UTC day, screening included. Once it is reached, the agent says so once in each channel where someone asks, then neither screens nor answers until the next day.
_Avoid_: run budget (one run's limits), quota, rate limit

**Feedback**:
A 👍 or 👎 reaction a person adds to an answer. The agent records it beside the answer's run and never acts on it; the owner reads the 👎 ones and decides which become eval cases.
_Avoid_: rating, label (the owner's marks), vote
