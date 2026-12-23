# Stablecoin news desk

Agent 2 turns one day of captured news feeds into a short digest of the stories about stablecoins, onchain payments and agentic payments. It is built six ways, as variants, so their cost, latency and quality can be compared on the same days.

## Language

### News in

**Feed**:
One public RSS or Atom URL the news desk captures, such as a publisher's main feed, one page of it, or one of its topic feeds. A publisher's feed captured in pages (`pymnts-1`, `pymnts-2`) counts as one feed.
_Avoid_: source (a research term), channel, endpoint

**Feed item**:
One entry in a feed: a title, a link, a short teaser and a publish time. The news desk never reads the article behind the link.
_Avoid_: article, post, news item

**Capture**:
One fetch of every feed, saved byte for byte with the time it was taken. Captures run on a schedule, outside any run, and are the only part of the news desk that fetches feeds.
_Avoid_: crawl, scrape, snapshot

**Corpus**:
Every capture taken so far, kept in a private store apart from the code, because it holds publishers' text.
_Avoid_: dataset, archive, cache

**News day**:
The feed items published in one UTC day, deduplicated by link, as built from the corpus; an item with no publish time counts on the day it was first captured, and is left out when that was its feed's first capture ever, since its age is unknown. A news day is complete when no feed has a gap in it: that feed's captures reach back to the start of the day, continue past its end, and each reaches back to the one before it. A feed with no publish times needs a capture from before the day, one from after it, and an item shared between each capture and the next. Once complete it is frozen: later captures never change it. A day that is still incomplete 48 hours after it ends becomes a partial day, unless more than half of its feeds have a gap.
_Avoid_: daily batch, day file

**Gap**:
A stretch of a news day in which a feed may have published items that no capture holds. It is a feed's, not the day's: the day names each feed that has one and why.
_Avoid_: hole, missing data, outage

**Not captured**:
A date the corpus says nothing about: it lies before the first capture ever, or no capture was taken on or after it.
_Avoid_: missing day, unknown day

**Not ready yet**:
A news day that still has a gap, or has not ended, while the corpus holds no capture from after its deadline, 48 hours after it ends. It may still become complete.
_Avoid_: pending, incomplete day

**Partial day**:
A news day that still had a gap 48 hours after it ended, in at most half of its feeds. It is frozen as it stood then and can be asked for; its digest names every feed with a gap. With gaps in more than half, the day is never answered. It is never a development day or an eval day.
_Avoid_: incomplete day (one that may still complete), degraded day

**Too many gaps**:
A news day that still had a gap in more than half of its feeds at its deadline. It is refused for good, since its digest would look like a quiet day's.
_Avoid_: failed day, broken day

**Development day**:
A complete news day the owner labels and the prompts draw their examples from. It is never an eval day.
_Avoid_: training day, sample day

### Digest out

**Relevance rule**:
The written rule, kept with the versioned prompt, that decides whether a feed item is in scope. It covers three areas: stablecoins; onchain payments (tokenised money that moves or settles on a chain, and changes to a network where stablecoins or tokenised assets settle, upgrades of public chains that carry a lot of stablecoins included); and agentic payments (AI agents that pay or handle money, also without a stablecoin). Other payments news with no relation to stablecoins is out of scope.
_Avoid_: filter, keyword list

**Ranking rule**:
The written rule, kept with the versioned prompt, that orders a digest's stories and so decides which are left out when a day has more than 10: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. Every variant uses the same one; the order is not graded.
_Avoid_: priority, score

**In scope**:
A feed item the relevance rule keeps. The model judges it; no keyword list does.
_Avoid_: relevant (alone), matching

**Story**:
One event reported by one or more in-scope feed items, merged into a single entry.
_Avoid_: cluster, topic, headline

**Digest**:
The news desk's answer for one news day: up to 10 stories, each with a category, its topics, a summary written from its items' titles and teasers only, and citations to those items. It says how many in-scope stories did not fit.
_Avoid_: report (a research term), newsletter, summary (one story has a summary)

**Stored digest**:
A finished digest, or a "not found", kept so that the same request gets it again without a new run. A change of prompt or model makes it a different request; a request marked fresh builds a new one, which replaces it.
_Avoid_: cached digest, checkpoint (unfinished work)

**Checkpoint**:
The valid output of one finished stage of a run that has not ended, kept so that the same request can go on from there after a timeout, a model outage or a crash.
_Avoid_: stored digest (finished work), cache, snapshot

**Category**:
What kind of news a story is: regulation, market, technology or business.
_Avoid_: section, type

**Topic**:
One of the three areas of the relevance rule a story touches: stablecoin, onchain payments or agentic payments. A story carries every topic it touches, at least one; topics are not graded.
_Avoid_: tag, label (a label is the owner's)

**Citation**:
A pointer from a story to one feed item of the same news day.
_Avoid_: source, link

### Digest to Slack

**News channel**:
The one Slack channel the news desk posts to, fixed by whoever runs it and never by a request.
_Avoid_: channel (alone: the team Slack agent's channels are any it is invited to), feed, room

**Digest message**:
What the news desk posts in the news channel for one news day: its digest, or one line that says why there is none.
_Avoid_: post (a feed item's word), delivery (a team Slack agent term), notification, newsletter

**Daily message**:
The digest message the news desk sends by itself, once for each news day: its digest when the day can be asked for, or one line when it has too many gaps or was given up. A requested message for the same day counts as it.
_Avoid_: scheduled digest, morning digest, cron

**Given up**:
Said of a news day the news desk no longer sends by itself, after several failed attempts at its daily message. The digest command does not take this into account.
_Avoid_: failed day, dead, skipped

**Requested message**:
The digest message somebody in the news channel asked for with the digest command. Asking again posts it again.
_Avoid_: on-demand digest, reply

**Digest command**:
The Slack command a person types in the news channel to ask for a digest message, with a date or without one for the newest news day that can be asked for. What goes wrong is told to that person alone.
_Avoid_: mention, question (a team Slack agent term), trigger

### Building it six ways

**Variant**:
One way of building the digest from the same news day, chosen per request. The variants are the baseline, chain, route, parallel, orchestrator-workers and evaluator-optimizer. None calls tools: code decides every next stage.
_Avoid_: version, implementation, pattern (a variant uses one)

**Baseline**:
The variant that builds the digest in one model call, so every other variant is measured against "one call".
_Avoid_: control, single-shot

**Chain**:
The variant that builds the digest in three stages: select the in-scope items, group them into stories in ranking order, write the first 10. A request that names no variant gets it.
_Avoid_: pipeline, sequence

**Route**:
The variant that selects and groups as the chain does, then sends each of the first 10 stories to the writer of its category. Code picks the writer.
_Avoid_: router (no model chooses), dispatch

**Parallel**:
The variant that takes three votes on every feed item of the day, then groups and writes the items in scope as the chain does.
_Avoid_: fan-out (how it calls), ensemble

**Orchestrator-workers**:
The variant that plans the day's stories in one call, then starts one worker for each of the first 10. Code starts the workers; the plan only says which stories there are and in what order.
_Avoid_: supervisor, delegation, hierarchy

**Orchestrator**:
The stage of that variant (`plan`) that reads the whole day and returns every story in ranking order, with its items and category.
_Avoid_: planner (code of the chain), manager, lead

**Worker**:
A child run that writes the topics and summary of one story and sees only that story's items. It spends an equal share of the tokens its run has left.
_Avoid_: writer (a stage), subagent, thread

**Vote**:
One of the three answers the model gives, each in a call of its own, to whether one feed item is in scope. Two of three put the item in scope. A failed vote, one refused or still invalid after its repair, counts as no; when more than one in ten of a run's votes fail, the run ends with an invalid answer.
_Avoid_: ballot, sample, child run (a vote is a step)

**Evaluator-optimizer**:
The variant in which a writer drafts the whole digest, the editor scores the draft, and the writer rewrites it at most twice.
_Avoid_: reflection, self-critique

**Draft**:
A whole digest the writer returned and code found valid, before it is chosen as the answer.
_Avoid_: version, candidate

**Review**:
What the editor returns for one draft: a score from 1 to 10 and the changes it wants.
_Avoid_: feedback, critique, verdict (the platform's judge gives one)

**Writer**:
A stage that writes the topics and summary of stories already chosen and grouped. The chain and the parallel variant have one for all stories; the route has one per category, which writes one story at a time. The orchestrator-workers variant has workers instead. The evaluator-optimizer's writer drafts and rewrites the whole digest, so it also chooses and groups.
_Avoid_: author, summariser, specialist

**Editor**:
The stage of the evaluator-optimizer variant that scores a draft digest against a rubric and says what to change. It is a stage, not a judge: its score never decides the run outcome.
_Avoid_: evaluator, critic, judge (the platform's judge grades evals)

**Editor pass**:
A draft scoring at or above the editor's pass mark. When no draft passes within two rewrites, the run still answers, with the best-scoring valid draft.
_Avoid_: approval, acceptance

**Transition condition**:
The code check that decides which stage comes next or whether a variant has reached its final state.
_Avoid_: guard (a platform term), rule, predicate

### Grading it

**Label**:
The owner's mark on one feed item of a news day: in scope or not, and the category of an in-scope item. Labels cover every item of the day, not only the items a variant picked. Fixture days are labelled the same way, but by whoever writes them, so a score on them shows a change, not quality.
_Avoid_: annotation, ground truth, judge verdict

**Label sheet**:
One file that lists every feed item of a complete news day for the owner to label. A day may have a second sheet, labelled later without looking at the first, to see how steady the labels are; the first stays the key.
_Avoid_: spreadsheet, labelled dataset

**Eval day**:
A complete news day the eval dataset pins as one eval case. The same eval days run through every variant.
_Avoid_: test day, case date

**Fixture day**:
A small hand-written news day kept with the code, such as an empty day, a day with an injection attempt or a day of near-duplicates. Tests and recordings use fixture days, never captured ones. Those with items also form a public eval set, run after every prompt change.
_Avoid_: sample corpus, mock day

**Selection precision**:
The share of the feed items a digest cites that the owner labelled in scope. It is gated.
_Avoid_: accuracy

**Selection recall**:
The share of a day's labelled in-scope items a digest cites. It is reported, not gated, since a digest holds at most 10 stories.
_Avoid_: coverage

**Category accuracy**:
Of the cited feed items the owner labelled in scope, the share whose story carries the owner's category, leaving out items the owner labelled as fitting none. It is reported, not gated.
_Avoid_: classification score
