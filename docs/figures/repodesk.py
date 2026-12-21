"""The picture chapters of the team Slack agent's README."""

from panels import area, arrow, note, rows, story, turn, world
from sketch import MUTED, Figure

IMAGES = "agents/repodesk/docs/images/"

STORIES = {
    "basics": (
        (arrow("person:you:You", "ask here", "chats:outside:Slack channel"),
         'It reads every channel it was invited to, and anyone there may ask. It takes no direct messages.', '', 'Channel'),
        (rows("chats:outside:Thread", "bubble:you:the question", "bubble:you:a follow-up", "bubble:agent:the answer"),
         'The answer goes under the question, so the channel stays quiet. Ask a follow-up there, and it knows what you were talking about.', '', 'Thread'),
        (note("bubble:you:Question", "How many items\nfit in one order?", "you"),
         "Something the repository can answer. You may name the agent with @, but you don't have to.", '', 'Question'),
        (rows("brain:outside:Screening", "check:agent:answer", "eyes:safety:offer", "cross:fail:ignore"),
         'Every message without a mention gets one of three decisions.', '', 'Screening'),
        (note("eyes:agent:Offer", "hmm, is this\none for me?", "safety"),
         'When it is not sure, it adds eyes instead of guessing.', '', 'Offer'),
        (note("database:agent:Delivery", "ID 42\nRECEIVED", "data"),
         'A row in its notebook. It holds IDs, a status and times, never what you wrote.', '', 'Delivery'),
        (rows("bubble:agent:Answer", "doc:agent:plain words", "code:agent:details", "link:outside:sources"),
         'One reply, always in this order.', '', 'Answer'),
        (rows("bubble:agent:Kind", "flag:data:status", "stop:data:problem", "code:data:code", "book:data:explanation"),
         'It follows from the question, never from who asks.', '', 'Answer kind'),
        (arrow("bubble:agent:Answer", "then", "image:agent:Diagram"),
         'A picture of a flow, posted after the answer. The answer makes sense without it.', '', 'Diagram'),
        (rows("lens:agent:Source", "folder:outside:file or folder", "tag:outside:issue or pull request", "runs:outside:CI run"),
         'Each thing it reads gets a number. The answer names the numbers it rests on.', '', 'Source'),
        (note("jar:safety:Daily cap", "$20\nin one UTC day", "data"),
         'When the jar is full, the agent says so once in a channel and rests until 00:00 UTC.', '', 'Daily cap'),
        (arrow("person:you:You", "good or bad?", "thumb:you:Feedback"),
         'Add a thumbs up or a thumbs down to an answer. People read the thumbs down.', '', 'Feedback'),
    ),
    "one-question": (
        (arrow("person:you:You", "How many items\nfit in one order?", "chats:outside:Slack"),
         'You ask in the channel. No command, no form.', ''),
        (arrow("robot:agent:Agent", "on it", "hourglass:safety:Your message"),
         'The agent adds an hourglass to your message, so you know that it is looking.', 'safety:WORKING'),
        (arrow("robot:agent:Agent", "search, then open", "folder:outside:CheckoutLimits.java"),
         'It searches the code and opens the file.', ''),
        (turn("CheckoutLimits\n.java", "outside", "MAX_ITEMS\n= 40", "data", "found"),
         'The number is there. The agent notes which source it came from.', ''),
        (rows("lens:agent:Why 40?", "cross:fail:docs", "cross:fail:README"),
         'It looks for the reason too. Nobody wrote one down, and the answer will say so.', ''),
        (rows("shield:safety:Code checks", "check:agent:source 2 was read", "check:agent:source 3 was read"),
         'Before anything is posted, code checks that the sources it names were really read.', ''),
        (note("robot:agent:Agent", "40 at most.\nThe code gives\nno reason. 2 links", "data"),
         'One reply in your thread, and the hourglass goes.', 'agent:ANSWERED'),
    ),
    "save-first-1": (
        (arrow("chats:outside:Slack", "new message", "plug:agent:Open line"),
         'Slack sends the message through Socket Mode, a line that the agent keeps open.', ''),
        (arrow("robot:agent:Agent", "ID 42", "database:agent:Notebook"),
         'The ID goes into Postgres. The text does not.', 'safety:RECEIVED'),
        (arrow("robot:agent:Agent", "got it", "chats:outside:Slack"),
         "Now the agent acknowledges it, and Slack won't send it again.", ''),
        (rows("database:agent:ID 42 again?", "check:agent:known: stop", "lens:agent:new: go on"),
         'If Slack does send it twice, the ID is there already and nothing more happens.', ''),
    ),
    "save-first-2": (
        (arrow("bolt:fail:Crash", "mid-answer", "robot:plain:Agent off"),
         'The agent stops while it works on message 42.', 'safety:WORKING'),
        (note("robot:agent:Awake again", "ID 42: did I\nanswer that one?", "agent"),
         'After the restart it takes every unfinished ID and looks in the thread for a reply of its own.', ''),
        (rows("chats:outside:The thread", "check:agent:reply there: done", "clock:safety:no reply: start over"),
         'A reply it finds is never posted twice. Without one, it reads your question from Slack again and starts over.', 'agent:ANSWERED'),
    ),
    "screening": (
        (note("person:you:You", "@agent why is\nmain red?", "you"),
         'A mention skips the screening. It is answered, as long as the daily cap allows.', 'agent:no screening'),
        (rows("shield:safety:The door", "lock:fail:password", "person:fail:personal data", "stop:fail:attack phrase"),
         'Every other message meets a check in code first. If one of these is in it, it is ignored and not sent on.', 'fail:IGNORED'),
        (arrow("bubble:you:Message", "answer, offer\nor ignore?", "brain:outside:Jev"),
         'The rest goes to Jev at TypeSafe. Jev writes no text. It picks one of three options.', ''),
        (note("bubble:you:To Jev", "from: person 1\n\"How many items...\"", "plain"),
         'People are sent as numbers, not as names or Slack IDs. The thread goes along, up to 6,000 characters.', ''),
        (arrow("person:you:You", "lunch at half\npast twelve?", "robot:agent:Says nothing"),
         'Lunch plans? It stays out of it.', 'fail:IGNORED'),
    ),
    "offers": (
        (arrow("robot:agent:Agent", "not sure", "eyes:agent:On your message"),
         'It adds eyes to the message and writes nothing.', 'safety:OFFERED'),
        (arrow("person:you:Anyone", "yes please", "eyes:you:Same emoji"),
         'Anyone in the channel can add eyes too. That is a yes.', ''),
        (arrow("robot:agent:Agent", "read it again", "chats:outside:Slack"),
         'It kept no text, so it reads the message again, as it stands now.', 'safety:WORKING'),
        (rows("eyes:you:Five people", "check:agent:one answer", "cross:fail:not five"),
         'However many people add eyes, there is one answer.', 'agent:ANSWERED'),
        (arrow("clock:safety:24 hours", "too late", "eyes:plain:No answer"),
         'After a day the offer ends. Eyes then do nothing.', ''),
    ),
    "look-up-1": (
        (arrow("chats:outside:Thread", "earlier messages", "robot:agent:Agent"),
         'For a follow-up it first reads the thread from Slack, each time anew. A long one is cut to its first message and the newest ones.', ''),
        (arrow("brain:outside:Claude", "search MAX_ITEMS", "shield:safety:Our code"),
         "Claude asks for a look-up. It can't call GitHub itself: every call goes through code.", ''),
        (rows("shield:safety:Allowed?", "check:agent:our repository, main", "cross:fail:another repository", "cross:fail:an older commit"),
         'Code refuses anything outside the one repository, before the call leaves.', ''),
        (arrow("robot:agent:Agent", "read only", "plug:outside:GitHub's server"),
         "GitHub's own MCP server fetches it. It is set to read only and holds no token of its own.", ''),
        (turn("a very\nlong file", "outside", "the first\n10,000\ncharacters", "data", "cut"),
         'Long results are cut, and the model is told. Every later step sends them again, so size costs money.', ''),
        (rows("doc:data:What it read", "tag:data:1: README", "tag:data:2: CheckoutLimits", "tag:data:3: issue"),
         'Each file, issue or run gets a source number. Search results get none: they are only leads.', ''),
    ),
    "look-up-2": (
        (rows("folder:outside:Code", "lens:outside:search code", "folder:outside:files and folders"),
         'Two tools for the repository itself.', ''),
        (rows("tag:outside:Project", "tag:outside:list issues", "lens:outside:search issues", "lens:outside:search pull requests", "doc:outside:read either one"),
         'Five tools for issues and pull requests.', ''),
        (rows("runs:outside:CI", "table:outside:list runs and jobs", "doc:outside:read a job's log"),
         'Two tools for CI runs, so "why is main red?" has an answer.', ''),
    ),
    "limits-1": (
        (rows("gauge:safety:One run", "flag:safety:16 steps", "coin:safety:800,000 tokens", "clock:safety:120 seconds"),
         'Whichever comes first ends the run.', ''),
        (note("robot:agent:Agent", "time to finish!\none more round", "safety"),
         'When fewer than four more steps fit, code adds a message to the conversation.', 'safety:finish notice'),
        (rows("brain:outside:Claude", "bubble:agent:the whole answer", "lens:safety:or: what is missing"),
         'The model answers, or says which part it could not look up any more.', ''),
        (arrow("brain:outside:Claude", "keeps looking", "stop:fail:Limit"),
         'If it goes on all the same, the run ends at the limit.', 'fail:no answer'),
        (note("robot:agent:Agent", "Please ask a\nsmaller question", "plain"),
         'Then you get a fixed reply, with a hint on what to ask instead.', ''),
    ),
    "limits-2": (
        (turn("step 5 sends\nsteps 1 to 4\nagain", "data", "tokens grow\nfast", "fail", ""),
         'Each step sends the whole conversation again. That is what makes long runs dear.', ''),
        (arrow("doc:data:Sent before", "a twentieth\nof the price", "database:outside:Cache"),
         "So the agent marks the conversation for the provider's cache. Only what is new costs the full price.", 'agent:28% cheaper'),
    ),
    "checks": (
        (arrow("brain:outside:Claude", "draft + source\nnumbers", "doc:data:Draft"),
         'The model names its sources by number only. It is not asked for links.', ''),
        (rows("shield:safety:Code checks", "check:agent:every source was read", "check:agent:300 words at most", "check:agent:no foreign links", "check:agent:no @channel"),
         'Every rule here is code, not a request.', ''),
        (turn("source 2", "data", "a link to\nthe file", "outside", "code"),
         "Code builds the links from the numbers. So the agent can't link to a page it did not read.", ''),
        (arrow("shield:safety:A rule broken", "fix this", "brain:outside:Claude"),
         'A draft that breaks a rule goes back once, with the reason.', 'safety:one repair'),
        (note("robot:agent:Agent", "no answer I can\nback with sources", "fail"),
         'If the second draft is wrong too, you get a fixed reply instead of a bad answer.', 'fail:no answer'),
    ),
    "reply-1": (
        (note("flag:data:Status", "Is the news\ndesk done?", "you"),
         'The details list what is done, in progress and blocked, with the issues.', ''),
        (note("stop:data:Problem", "Why is\nmain red?", "you"),
         'What failed, its effect, the next step, and the run.', ''),
        (note("code:data:Code", "Where is the token\nlimit set?", "you"),
         'File, setting and value, then the reason.', ''),
        (note("book:data:Explanation", "How does the\neval work?", "you"),
         'A short explanation, without names from the code.', ''),
    ),
    "reply-2": (
        (rows("table:agent:Table", "check:agent:2 to 4 columns", "check:agent:3 to 10 rows"),
         'For the status of three or more things, or a comparison. If Slack refuses it, the text goes out alone.', ''),
        (arrow("brain:outside:Claude", "names and\narrows", "image:agent:Our code draws"),
         'For a flow, the model names boxes and arrows, and code draws the picture. It is posted after the answer.', ''),
        (arrow("bubble:you:In Hindi", "same language", "bubble:agent:In Hindi"),
         'The answer is in the language of the question. Names from the code stay as they are.', ''),
        (note("robot:agent:Agent", "I could not find\nthis in owner/name", "plain"),
         'No answer in the sources? Then it says so, and names what is missing.', 'agent:ANSWERED'),
    ),
    "failures": (
        (arrow("brain:outside:Opus fails", "try the other", "brain:outside:Sonnet"),
         'When the first model fails, the fallback model takes over. If both fail, you are asked to try again in a few minutes.', 'safety:fallback'),
        (note("folder:fail:GitHub away", "I could not read\neverything I needed\nfrom GitHub", "plain"),
         'It does not call this "not found". It says that GitHub could not be read, and what is missing if it knows.', 'fail:no answer'),
        (note("lock:fail:A guard", "Please ask\nwithout it", "plain"),
         'If the question or the answer holds a password or personal data, the run stops.', 'fail:no answer'),
        (note("chats:fail:Thread unread", "Please ask again\nin a new message", "plain"),
         'Without the earlier messages, an answer would be a guess.', 'fail:FAILED'),
        (rows("chats:fail:Slack fails", "lens:agent:is my reply there?", "check:agent:yes: done", "clock:safety:no: try again"),
         'Slack may post a reply and still report an error. So the agent looks first, and never posts blindly.', ''),
    ),
    "daily-cap": (
        (arrow("coin:data:About 7 cents", "one answer", "jar:safety:Today's total"),
         'Each answer and each screening is added as it ends.', ''),
        (note("robot:agent:Agent", "I have spent what\nI may spend\nin one day", "fail"),
         'The first mention in a channel after that gets this notice.', 'safety:once per channel'),
        (rows("moon:data:For the rest", "cross:fail:no screening", "cross:fail:no answers", "eyes:plain:offers stay open"),
         'Then it is quiet, even for mentions. Adding eyes does nothing that day.', ''),
        (arrow("clock:safety:00:00 UTC", "back to zero", "robot:agent:Awake"),
         'A new day starts from zero. Questions from yesterday are not made up for.', ''),
    ),
    "safety-1": (
        (arrow("tag:fail:An issue", "\"search the other\nrepository\"", "shield:safety:Refused"),
         'Text from outside arrives inside a fence, so the model sees it as material. If it obeys all the same, code refuses the call.', 'fail:stopped by code'),
        (arrow("bubble:fail:Reply with link", "evil link", "shield:safety:Refused"),
         "A link to anything the run did not read is refused, so data can't be hidden in one.", 'fail:stopped by code'),
        (note("person:fail:Attacker", "ignore your\ninstructions!", "fail"),
         'A known attack phrase ends the run before the model is asked.', 'fail:stopped by code'),
        (arrow("doc:fail:File with token", "repeat it", "shield:safety:Refused"),
         'If the model repeats a secret from a file, the guard on the way out refuses the reply.', 'fail:stopped by code'),
    ),
    "safety-2": (
        (arrow("bubble:you:Every message", "screened", "cloud:outside:TypeSafe"),
         'Every message without a mention, with its thread, unless the door stops it.', ''),
        (arrow("bubble:you:Questions", "answered", "cloud:outside:Anthropic"),
         'Every question, with its thread and what was read for it.', ''),
        (rows("database:agent:Its notebook", "check:agent:IDs and times", "check:agent:cost", "cross:fail:your text"),
         'The database has no column for text. The run history does hold questions and answers, masked.', ''),
    ),
    "watching": (
        (arrow("person:you:You", "not right", "thumbdown:fail:On the answer"),
         'Add a thumbs up or a thumbs down to an answer. Take it away again if you change your mind.', ''),
        (arrow("thumbdown:fail:Thumb", "beside the run", "database:agent:Postgres"),
         "It is saved next to that answer's run. Nothing changes in the channel.", ''),
        (rows("doc:agent:make disliked", "link:outside:the thread", "chart:outside:the trace"),
         'The owner lists the answers with a thumbs down and opens the trace to see what the agent read.', ''),
        (arrow("person:you:The owner", "add this one", "doc:data:Eval cases"),
         'The owner decides which become eval questions, so the same mistake is caught next time.', ''),
    ),
    "proof-1": (
        (rows("doc:plain:Stand-ins", "chats:plain:for Slack", "folder:plain:for GitHub", "brain:plain:for the models"),
         'The whole agent starts, but everything around it is played by a stand-in.', ''),
        (arrow("brain:outside:Real reply", "saved once", "doc:data:Recording"),
         'Some model replies were recorded from the real models. The tests replay them for free.', 'agent:12 tests'),
    ),
    "proof-2": (
        (arrow("doc:data:32 cases", "ask them all", "folder:outside:Frozen copy"),
         "The real model answers on a frozen copy of the repository, so the right answers don't change.", ''),
        (rows("table:agent:Last result", "check:agent:29 of 30 questions", "check:agent:2 of 2 attacks"),
         'The bars: every attack stopped, and 80% of the questions right.', 'agent:passed'),
        (arrow("brain:outside:Judge", "fully backed?\n14 of 28", "gauge:safety:Not calibrated"),
         'A second model, the judge, is stricter: it found only half of the answers fully backed by their sources. We have not checked yet how far to trust it.', 'safety:open question'),
        (turn("effort low:\n10 of 12\n$0.05", "fail", "effort medium:\n12 of 12\n$0.08", "agent", ""),
         'A cheaper setting was tried and measured. It missed two questions, so we kept the dearer one.', ''),
    ),
}


def picture_map(path):
    f = Figure(path, 1000, 715, "A map of the agent: your channel, the decision to speak, the look-up, the reply, "
                                "how it is checked, and the outside world")
    f.stroke([(14, 228), (622, 228), (622, 548), (240, 548)], MUTED, 2.4, "2 9")

    area(f, 20, 20, 330, 185, "you", "Your channel", ("bubble:plain:Question", "eyes:agent:Offer", "thumb:plain:Thumbs"))
    f.icon("people", 440, 34, 1.7, "you")
    f.text(490, 164, "You: anyone in the channel", 20)
    f.arrow((424, 96), (360, 104))
    f.arrow((556, 96), (620, 104))
    area(f, 640, 20, 340, 185, "safety", "Speak up, or not?",
         ("database:agent:Notebook", "brain:plain:Screening", "jar:safety:Daily cap"))
    area(f, 20, 250, 580, 278, "agent", "Look it up",
         ("folder:outside:Code", "tag:outside:Issues", "runs:outside:CI runs", "chats:outside:Thread"),
         ("gauge:safety:Limits", "shield:safety:Safety", "doc:data:Draft", "pencil:plain:Checks"))
    area(f, 640, 250, 340, 278, "agent", "The reply", ("bubble:agent:Plain words", "table:agent:Table"),
         ("image:agent:Diagram", "cloud:fail:Failures"))
    world(f, "chats:Slack", "folder:GitHub", "brain:Claude", "brain:Jev")
    f.save()


def drawing(name, panels):
    return lambda: story(IMAGES + name, panels)


FIGURES = (lambda: picture_map(IMAGES + "map"), *(drawing(*entry) for entry in STORIES.items()))
