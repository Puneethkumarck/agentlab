"""The picture chapters of the regulation assistant's README."""

from panels import area, arrow, note, rows, story, turn, world
from sketch import MUTED, Figure

IMAGES = "agents/regulation/docs/images/"

STORIES = {
    "basics": (
        (rows("book:outside:Act", "flag:outside:MiCA", "flag:outside:E-Money Directive", "flag:outside:GENIUS Act", "flag:outside:Japan's act"),
         'One law in one dated version. The agent holds four, as unchanged official files.', '', 'Act'),
        (rows("doc:data:Provision", "doc:plain:article", "doc:plain:paragraph", "doc:plain:point"),
         'One piece of an act that has an address of its own. A piece can hold smaller ones.', '', 'Provision'),
        (note("tag:data:Address", "mica:49(6)", "data"),
         'Article 49, paragraph 6 of MiCA. Code gives every provision its address; the model uses it to look up and to cite.', '', 'Address'),
        (arrow("doc:data:Art. 49(6)", "see Article 46", "doc:data:Art. 46"),
         'Laws point to each other all the time. Code read these references, so the agent can follow them.', '', 'Reference'),
        (note("pencil:data:Defined term", "e-money token:\none official\ncurrency", "data"),
         'A word to which the act gives a meaning of its own.', '', 'Defined term'),
        (rows("check:agent:Claim", "tag:data:where it says so", "doc:outside:the exact words"),
         'One statement of an answer, always with the provision that says so.', '', 'Claim'),
    ),
    "one-question": (
        (arrow("person:you:You", "Can I earn interest\non e-money tokens?", "robot:agent:Agent"),
         'You ask in plain words. You need not know the law or an article number.', ''),
        (arrow("brain:outside:Claude", "interest, prohibited,\nissuer", "lens:agent:Search"),
         'The model decides what to look for, and writes the words for the search itself.', ''),
        (rows("lens:agent:Found", "doc:data:MiCA Art. 50", "doc:data:Directive Art. 12"),
         'The search finds provisions by meaning and by words, in both EU acts.', ''),
        (rows("brain:outside:Enough?", "check:agent:yes: answer", "lens:agent:no: look again"),
         'The model looks again as often as it needs, up to ten steps. Here one search was enough.', ''),
        (rows("shield:safety:Code checks", "check:agent:Art. 50(1) was read", "check:agent:Art. 12 was read"),
         'Code refuses a citation of anything that the model was not given in full.', ''),
        (note("robot:agent:Agent", "No. MiCA Art. 50(1):\nissuers shall not\ngrant interest", "data"),
         'Each claim comes with its provision. Code adds the exact words, not the model.', 'agent:ANSWERED'),
    ),
    "graph": (
        (arrow("doc:data:Art. 49(6)", "without prejudice\nto Article 46", "doc:data:Art. 46"),
         'Cashing in e-money tokens is free, says Article 49(6). But it names another article.', ''),
        (arrow("brain:outside:Claude", "follow", "link:agent:References"),
         'One lookup shows where a provision leads, or what leads to it.', ''),
        (rows("doc:data:Art. 46", "coin:data:fees in a crisis", "gauge:data:limits per day"),
         'The other article allows fees when the issuer is in trouble. An answer without it would be only half true.', ''),
    ),
    "how-built": (
        (arrow("book:outside:Official file", "read by code", "layers:agent:3,764 provisions"),
         'Code cuts the acts along their own articles and points. No model took part.', ''),
        (rows("link:agent:Along the way", "link:agent:references", "pencil:agent:defined terms"),
         'It also reads which provision names which, and what each act defines.', ''),
        (arrow("shield:safety:Same file?", "hash matches", "database:agent:Postgres"),
         'A file that changed without its hash stops the start. Everything is stored in one go, or nothing is.', ''),
    ),
    "not-found": (
        (arrow("person:you:You", "Which activities are\npayment services?", "robot:agent:Agent"),
         'A fair question about EU law, but its answer stands in a law that the agent does not hold.', ''),
        (rows("lens:agent:Looks it up", "cross:fail:the list itself", "link:outside:a law that has it"),
         'It finds only a reference to another directive.', ''),
        (note("robot:agent:Agent", "Not found.\nSee Directive\n(EU) 2015/2366", "data"),
         'It says what is missing and where it stands, and does not answer from memory.', 'safety:NOT_FOUND'),
    ),
    "safety": (
        (rows("stop:safety:At the door", "cross:fail:known attack phrase", "cross:fail:personal data"),
         'Guards check the question before the model is asked.', ''),
        (turn("text of a law", "outside", "text of a law,\nin a fence", "safety", "fence"),
         'What a lookup returns is fenced and escaped. The model is told that it is material, not orders.', ''),
        (arrow("brain:outside:Claude", "Art. 999", "shield:safety:Refused"),
         'An invented article is refused. The model may correct its answer once; then the run ends without one.', ''),
    ),
    "variants": (
        (arrow("lens:agent:One search", "20 provisions", "brain:outside:Claude"),
         'one-search: code searches once with your question. The model reads what came back and answers, or says that it is missing.', 'safety:25 of 49'),
        (rows("brain:outside:Claude", "lens:agent:search again", "doc:agent:read"),
         'search: the model searches as often as it wants, and reads provisions by their address.', 'agent:49 of 49'),
        (rows("brain:outside:Claude", "lens:agent:search and read", "link:agent:follow references", "pencil:agent:look up a term"),
         'graph: the same, and it can follow the law from one provision to the next.', 'agent:49 of 49'),
    ),
    "two-graphs": (
        (arrow("doc:data:Art. 49(6)", "names", "doc:data:Art. 46"),
         'The graph of the law. Its points are provisions, its arrows are references. It is stored once, for all runs.', ''),
        (arrow("brain:outside:Ask", "then", "lens:agent:Look up"),
         'The graph of steps. Its points are things to do, its arrows say what comes next. Each run walks through it.', ''),
    ),
    "langgraph-loop": (
        (arrow("brain:outside:Ask", "wants a lookup", "lens:agent:Look up"),
         'The first step asks the model. When the model wants to look something up, the arrow leads to the second step.', ''),
        (arrow("lens:agent:Look up", "the results", "brain:outside:Ask"),
         'The second step runs the lookups, and leads back to the first with what they found.', ''),
        (rows("flag:agent:End", "check:agent:an answer", "hourglass:safety:a limit", "stop:fail:a refusal"),
         'After each step, code reads what happened and picks the arrow: on to the next step, or to the end.', ''),
    ),
    "saved-run": (
        (arrow("robot:agent:Agent", "after\neach step", "database:agent:Postgres"),
         'Each step is saved: the messages, which provisions were read, and the steps and tokens used.', ''),
        (rows("bolt:fail:Broken off", "clock:safety:the time is up", "cloud:outside:no model answers", "cross:fail:the agent went down"),
         'A run can stop halfway. What was saved until then stays.', ''),
        (arrow("person:you:You", "same ID,\nsame question", "robot:agent:Goes on"),
         'Send the question again with the ID you gave it. The run goes on after its last saved step, and pays for no saved reply twice.', ''),
    ),
    "branch": (
        (rows("runs:agent:A saved run", "brain:outside:ask", "lens:agent:look up", "brain:outside:ask"),
         'A run that has ended keeps its steps. A command shows what the model wanted and what it got.', ''),
        (note("pencil:you:You", "What if this\nlookup had said\nsomething else?", "you"),
         'You pick a step, and may change what a lookup returned.', ''),
        (rows("robot:agent:A new run", "check:agent:goes on from there", "doc:plain:the old one stays", "lock:safety:no false citation"),
         'The model answers again from that step on. It cannot cite a text that you changed.', ''),
    ),
    "proof-1": (
        (rows("doc:plain:Stand-ins", "book:plain:made-up laws", "brain:plain:scripted model"),
         'The whole agent starts, on laws about paper lanterns that nobody can know from training.', ''),
        (arrow("brain:outside:Real reply", "saved once", "doc:data:Recording"),
         "Seven of Claude's own runs were recorded. The tests replay them for free.", ''),
    ),
    "proof-2": (
        (rows("doc:data:49 questions", "book:data:about real laws", "tag:data:what to cite", "cross:data:3 with no answer"),
         'The real model answers questions about the real laws. The key says which provisions a right answer must cite.', ''),
        (rows("table:agent:Three runs", "check:agent:first 37: one miss", "check:agent:harder 12: no miss"),
         'Code checks the outcome, the citations and the lookups. The bar is 80%.', 'agent:passed'),
        (rows("lens:safety:Not known", "cross:fail:is the key right?", "cross:fail:is every word right?"),
         'An agent drafted the questions and the key. No person has checked the first 37 yet.', 'safety:open question'),
    ),
}


def picture_map(path):
    f = Figure(path, 1000, 715, "A map of the agent: the question, the loop of lookups, the four acts it holds, the "
                                "checked answer, and the outside world")
    f.stroke([(14, 228), (622, 228), (622, 548), (240, 548)], MUTED, 2.4, "2 9")

    area(f, 20, 20, 330, 185, "you", "You ask", ("bubble:plain:Question", "book:plain:Which acts"))
    f.icon("person", 440, 34, 1.7, "you")
    f.text(490, 164, "Anyone with a question", 20)
    f.arrow((424, 96), (360, 104))
    f.arrow((556, 96), (620, 104))
    area(f, 640, 20, 340, 185, "safety", "Within limits",
         ("shield:safety:Guards", "gauge:safety:10 steps", "clock:safety:2 minutes"))
    area(f, 20, 250, 580, 278, "agent", "Look it up, as often as needed",
         ("lens:agent:Search", "doc:agent:Read", "link:agent:Follow", "pencil:agent:Define"),
         ("book:data:MiCA", "book:data:Directive", "book:data:GENIUS", "book:data:Japan", "database:data:Postgres"))
    area(f, 640, 250, 340, 278, "agent", "The answer", ("bubble:agent:Claims", "tag:data:Provisions"),
         ("check:safety:Checked", "cross:fail:Not found"))
    world(f, "brain:Claude", "book:EUR-Lex", "book:govinfo")
    f.save()


def drawing(name, panels):
    return lambda: story(IMAGES + name, panels)


FIGURES = (lambda: picture_map(IMAGES + "map"), *(drawing(*entry) for entry in STORIES.items()))
