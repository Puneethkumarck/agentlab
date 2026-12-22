"""The picture chapters of the regulation assistant's README."""

from panels import area, arrow, note, rows, story, turn, world
from sketch import MUTED, Figure

IMAGES = "agents/regulation/docs/images/"

STORIES = {
    "basics": (
        (rows("book:outside:Act", "flag:outside:MiCA", "flag:outside:E-Money Directive", "flag:outside:GENIUS Act"),
         'One law in one dated version. The agent holds three, as unchanged official files.', '', 'Act'),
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
        (arrow("book:outside:Official file", "read by code", "layers:agent:2,633 provisions"),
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
}


def picture_map(path):
    f = Figure(path, 1000, 715, "A map of the agent: the question, the loop of lookups, the three acts it holds, the "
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
         ("book:data:MiCA", "book:data:Directive", "book:data:GENIUS", "database:data:Postgres"))
    area(f, 640, 250, 340, 278, "agent", "The answer", ("bubble:agent:Claims", "tag:data:Provisions"),
         ("check:safety:Checked", "cross:fail:Not found"))
    world(f, "brain:Claude", "book:EUR-Lex", "book:govinfo")
    f.save()


def drawing(name, panels):
    return lambda: story(IMAGES + name, panels)


FIGURES = (lambda: picture_map(IMAGES + "map"), *(drawing(*entry) for entry in STORIES.items()))
