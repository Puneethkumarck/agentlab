# Study coach

Agent 5 teaches one course to a learner over many sessions. It remembers what the learner said about themselves, asks questions at the moment they are about to be forgotten, and knows from the answers what the learner can do.

## Language

### The course

**Course**:
The material the study coach teaches: its concepts and their questions, written by a person and kept in the repository. The agent only reads it.
_Avoid_: corpus (agent 4's word), curriculum, syllabus

**Concept**:
One idea of the course, with a note that explains it and the concepts a learner needs first.
_Avoid_: topic, lesson, skill, chapter

**Question**:
One thing the course asks about a concept, with its key points and a hint. What a learner asks the coach is a message, not a question.
_Avoid_: card, flashcard, quiz item, exercise

**Key point**:
One statement a right answer to a question must make. The course fixes them; the model only says which ones an answer made.
_Avoid_: rubric, criterion, expected answer

### Studying

**Learner**:
The person who studies, known by a name that the request carries. Everything the coach stores belongs to exactly one learner.
_Avoid_: user, student, tenant

**Session**:
The platform's session: here the turns of one learner on one sitting. It is open until it is closed, and a learner has at most one open session.
_Avoid_: conversation, chat, thread

**Turn**:
One message of the learner and the coach's reply to it. A turn is one run, and it is stored whole when that run ends with an answer, or not at all.
_Avoid_: exchange, round, step (one model call)

**Message**:
What the learner writes in a turn, in their own words.
_Avoid_: question (the course asks those), prompt, input

**Material**:
Text the learner hands over with a message that is not their own words, such as an article. The coach may explain it. Nothing in it can become a memory.
_Avoid_: attachment, document, context

**Compaction**:
Replacing the older turns of a session by a summary in what the model is shown. The stored turns stay as they are.
_Avoid_: trimming, truncation

**Summary**:
What the model wrote about the turns that are no longer shown to it. It is replaced by the next summary, and never takes the place of a stored turn.
_Avoid_: notes, history, episode (that is about a closed session)

**Fork**:
A new session that starts with the turns of another one up to a chosen turn. Going back to an earlier point is a fork; the first session keeps all its turns.
_Avoid_: rewind (for the result), branch, undo

### Remembering

**Memory**:
One short statement about the learner that outlives the session: a fact or a preference. It names the turn it came from and the learner's words that support it.
_Avoid_: note (the course's), knowledge, profile

**Fact**:
A memory of what is true about the learner, such as their work, goal or time to study. Never a statement about the subject, and never about how well they know it.
_Avoid_: semantic memory (the books' word)

**Preference**:
A memory of how the learner likes to be taught, such as "code first, then the theory".
_Avoid_: procedural memory (the books' word), instruction, setting

**Episode**:
What happened in one closed session: the concepts it was about, what was hard and what comes next. Written once, when the session closes or, if that failed, when the next one opens.
_Avoid_: episodic memory (the books' word), summary (compaction's word)

**Recall**:
Finding episodes of earlier sessions by what they were about.
_Avoid_: retrieval (a concept of the course), search (agent 4's word), memory lookup

**Proposal**:
A memory the model suggests with its reply. Code and a separate check decide whether it is stored.
_Avoid_: draft, candidate

**Superseded**:
Said of a memory that a newer one replaced. It is kept with the time it stopped being true, and is no longer shown to the model.
_Avoid_: overwritten, deleted (a person deletes a memory for good), outdated

### Knowing

**Review**:
One answer of a learner to a question of the course, with its rating and the time it was given. Reviews are never changed.
_Avoid_: attempt, test, quiz

**Asking**:
One time that a question is put to a learner, by its number: the first, the second and so on. It takes one answer, which becomes a review.
_Avoid_: attempt, prompt, round

**Mark**:
What the model says about one key point: whether an answer makes it, and with which words of the answer. Code refuses a mark whose words are not there, and derives the rating from the rest.
_Avoid_: verdict, tick, score

**Hint**:
A nudge that the course has for each question. A learner may ask for it before they answer, and the rating is then hard at best.
_Avoid_: clue, tip

**Rating**:
What a review was worth: again, hard or good. Code derives it from the key points and the hint, never the model.
_Avoid_: score, grade

**Due**:
Said of a question whose chance of being remembered has fallen to the wanted level, so it is time for the next review.
_Avoid_: overdue, scheduled

**Mastery**:
The estimated probability that a learner knows a concept, from their reviews alone. What a learner says about their knowledge never changes it.
_Avoid_: level, progress (all concepts together), confidence

**Ready**:
Said of a concept that is not mastered yet while everything it needs first is.
_Avoid_: unlocked, available

**Waiting**:
Said of a concept that is not mastered, and needs one first that is not mastered either.
_Avoid_: locked, blocked

**Progress**:
The mastery and the state of every concept of the course for one learner, with their due questions.
_Avoid_: score, level, statistics
