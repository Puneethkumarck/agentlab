"""The figures of the team Slack agent's README."""

from sketch import INK, MUTED, ROLES, Figure


IMAGES = "agents/repodesk/docs/images/"


def big_idea():
    f = Figure(IMAGES + "big-idea", 1000, 380, "A question in Slack gets one answer in its thread, with links to the sources")
    f.box(24, 24, 560, 332, "plain")
    f.circle(62, 64, 20, "you")
    f.text(94, 58, "a teammate", 18, "start", MUTED)
    f.text(94, 84, "How many items fit in one order?", 23, "start")
    f.stroke([(62, 92), (62, 150), (86, 150)], MUTED, 1.8)
    f.icon("robot", 92, 126, 0.75, "agent")
    f.box(146, 112, 420, 224, "data", radius=10)
    f.text(162, 144, "One order can hold 40 items at most. ...", 21, "start")
    f.text(162, 184, "File:  CheckoutLimits.java", 19, "start", MUTED)
    f.text(162, 210, "Setting:  MAX_ITEMS = 40", 19, "start", MUTED)
    f.text(162, 246, "The code does not give a reason for the value 40.", 19, "start", MUTED)
    f.text(162, 300, "Sources:  CheckoutLimits.java,  README.md", 19, "start", ROLES["you"][1])
    notes = [("for everyone:", "the answer, in plain words", 148), ("for developers:", "where it is in the code", 200), ("for doubters:", "links to check it", 300)]
    for who, what, y in notes:
        f.arrow((652, y - 6), (592, y - 6), colour=MUTED)
        f.text(664, y, who, 21, "start", ROLES["agent"][1])
        f.text(664, y + 25, what, 19, "start")
    f.save()


def reactions():
    f = Figure(IMAGES + "three-reactions", 1000, 400, "Every message is answered, offered an answer, or left in peace")
    f.icon("chats", 30, 130, 1.4, "you")
    f.text(72, 240, "a message", 21)
    f.arrow((126, 166), (168, 166))
    f.box(178, 106, 170, 122, "safety")
    f.text(263, 148, "Is this a\nquestion for me?", 20)
    f.text(263, 212, "Jev decides", 19, colour=MUTED)
    rows = [("robot", "agent", "Yes: answer", "\"How many items fit in one order?\"", "0.97 for answer", 24),
            ("eyes", "safety", "Not sure: offer", "adds eyes to the message; add them too and it answers", "waits 24 hours", 140),
            ("cross", "plain", "No: stay silent", "\"Shall we get lunch at half past twelve?\"", "1.00 for ignore", 256)]
    for icon, role, title, example, score, y in rows:
        f.arrow((352, 166), (384, 166), (396, y + 48), (424, y + 48), colour=ROLES[role][1])
        f.box(434, y, 542, 98, role)
        f.icon(icon, 450, y + 22, 0.9, role)
        f.text(522, y + 40, title, 23, "start")
        f.text(962, y + 40, score, 18, "end", MUTED)
        f.text(522, y + 74, example, 19, "start")
    f.text(500, 386, "Mention it with @ and this step is skipped: you asked, so it looks it up.", 20, colour=MUTED)
    f.save()


def question():
    f = Figure(IMAGES + "one-question", 1000, 400, "Five steps from a question to an answer with two sources")
    steps = [("lens", "Search", "\"max items order\"", "a guess at\nthe words"), ("lens", "Search again", "\"MAX_ITEMS\"", "and list the\ntop folder"),
             ("code", "Read", "CheckoutLimits\n.java", "and the\nREADME"), ("lens", "Look for why", "\"items\" in docs", "is a reason\nwritten down?"),
             ("bubble", "Answer", "40, sources 2\nand 3", "and \"no reason\nis given\"")]
    for i, (icon, title, data, note) in enumerate(steps):
        x = 20 + i * 195
        role = "agent" if i == 4 else "outside"
        f.box(x, 24, 172, 262, "plain")
        f.circle(x + 24, 48, 14, "plain")
        f.text(x + 24, 54, str(i + 1), 18)
        f.icon(icon, x + 58, 50, 0.9, role)
        f.text(x + 86, 136, title, 22, colour=ROLES[role][1])
        f.labelled(x + 10, 150, 152, 58, data, "data" if i == 4 else "outside", 18)
        f.text(x + 86, 236, note, 19)
        if i < 4:
            f.arrow((x + 174, 150), (x + 193, 150))
    f.text(500, 326, "Code search gives only leads: its index can be behind. A file gets a source number once it is read.", 20)
    f.text(500, 364, "Step 4 is the interesting one. It found no reason, so the answer says that none is written down.", 20, colour=ROLES["agent"][1])
    f.save()


def crash():
    f = Figure(IMAGES + "never-twice", 1000, 350, "The message ID is saved before Slack is told, so a crash loses nothing")
    steps = [("chats", "you", "A message\narrives"), ("database", "safety", "Save its ID"), ("check", "agent", "Tell Slack:\ngot it"),
             ("robot", "agent", "Look up\nthe answer"), ("bubble", "data", "Post the\nreply"), ("database", "safety", "Mark it\nANSWERED")]
    for i, (icon, role, text) in enumerate(steps):
        x = 24 + i * 162
        f.box(x, 24, 138, 140, role)
        f.icon(icon, x + 43, 36, 0.85, role)
        f.text(x + 69, 118, text, 20)
        if i < 5:
            f.arrow((x + 141, 94), (x + 159, 94))
    for x, title, note in ((176, "stops before saving?", "Slack sends\nthe message again"), (498, "stops while working?", "it starts over\nat the next start"),
                           (822, "stops after posting?", "it finds its own reply\nand does not post again")):
        f.icon("bolt", x - 18, 178, 0.6, "fail")
        f.text(x, 240, title, 21, colour=ROLES["fail"][1])
        f.text(x, 268, note, 19)
    f.text(500, 332, "Postgres keeps IDs and states, never the text of a message.", 20, colour=MUTED)
    f.save()


def privacy():
    f = Figure(IMAGES + "where-text-goes", 1000, 360, "Where the text of a message goes: to TypeSafe and Anthropic, but not into the database")
    f.icon("chats", 40, 124, 1.4, "you")
    f.text(82, 236, "Slack", 22)
    f.arrow((138, 162), (186, 162))
    f.box(196, 92, 210, 140, "agent")
    f.icon("robot", 270, 102, 1.0, "agent")
    f.text(301, 196, "the agent", 22)
    rows = [("TypeSafe (Jev)", "the message and its thread,\nto decide if it is a question", "outside", 22),
            ("Anthropic (Claude)", "the question, its thread and\nwhat it read on GitHub", "outside", 132),
            ("Postgres", "IDs, states and cost.\nNo text.", "safety", 242)]
    for title, note, role, y in rows:
        f.arrow((410, 162), (446, 162), (462, y + 46), (506, y + 46), colour=ROLES[role][1])
        f.box(516, y, 460, 94, role)
        f.text(532, y + 54, title, 22, "start")
        f.text(836, y + 40, note, 18)
    f.text(216, 286, "Secrets, personal data and known\nattack phrases are stopped here first.", 19, colour=ROLES["safety"][1])
    f.save()


def cap():
    f = Figure(IMAGES + "daily-cap", 1000, 270, "Spending adds up to a daily cap of 20 dollars, then the agent stops until midnight")
    f.icon("coin", 30, 72, 1.2, "safety")
    f.box(130, 78, 640, 56, "plain", radius=8)
    f.box(130, 78, 189, 56, "safety", radius=8)
    f.text(224, 113, "$5.91 spent", 22)
    f.text(545, 113, "still free today", 20, colour=MUTED)
    f.stroke([(770, 56), (770, 156)], ROLES["fail"][1], 3)
    f.text(770, 44, "$20", 25, colour=ROLES["fail"][1])
    f.text(884, 94, "one notice per\nchannel, then silence\nuntil 00:00 UTC", 19, colour=ROLES["fail"][1])
    f.text(450, 190, "Each call is added as it ends. An answer that is being written is finished.", 20)
    f.text(450, 226, "$5.91 is the real figure of 2026-12-20, the same as in the screenshot below.", 19, colour=MUTED)
    f.save()


FIGURES = (big_idea, reactions, question, crash, privacy, cap)
