"""The figures of the root README."""

from sketch import INK, MUTED, ROLES, Figure, strip


def safety_rails():
    f = Figure("docs/images/safety-rails", 1000, 350, "Every model call passes a guard, a budget, a cost meter and a fallback on its way to Claude")
    gates = [
        ("shield", "Guard", "Is this an attack?\nIs it a secret?"),
        ("hourglass", "Budget", "Any steps, tokens\nand time left?"),
        ("coin", "Cost", "Slack agent only:\nadd to today's bill"),
        ("gauge", "Fallback", "Opus down?\nUse Sonnet."),
    ]
    f.icon("robot", 22, 96, 1.4, "agent")
    f.text(64, 212, "the run", 21)
    for i, (icon, title, note) in enumerate(gates):
        x = 154 + i * 172
        f.box(x, 42, 144, 222, "safety")
        f.icon(icon, x + 45, 58, 0.95, "safety")
        f.text(x + 72, 140, title, 25)
        f.text(x + 72, 228, note, 18)
        f.arrow((x - 26, 158), (x - 4, 158))
        f.arrow((x - 4, 178), (x - 26, 178), colour=MUTED)
    f.arrow((816, 158), (850, 158))
    f.arrow((850, 178), (816, 178), colour=MUTED)
    f.circle(916, 150, 50, "outside")
    f.icon("star", 886, 120, 1.0, "outside")
    f.text(916, 232, "Claude", 23)
    f.arrow((226, 268), (226, 300), colour=ROLES["fail"][1])
    f.text(246, 304, "refused: the run ends here, before Claude is paid", 21, "start", ROLES["fail"][1])
    f.text(500, 336, "The reply comes back through the same gates.", 19, colour=MUTED)
    f.save()


def outcomes():
    f = Figure("docs/images/outcomes", 1000, 350, "One run ends in exactly one of nine outcomes")
    f.icon("robot", 36, 106, 1.6, "agent")
    f.text(84, 238, "one run", 23)
    groups = [
        ("agent", "It did its job", ["ANSWERED", "NOT_FOUND"], "An honest \"I don't know\" counts as success."),
        ("safety", "It hit a limit", ["STEP_LIMIT", "BUDGET_EXHAUSTED", "TIMEOUT", "STAGNATED"], "Nobody gets a half-checked answer."),
        ("fail", "It was stopped", ["GUARD_TRIPPED", "INVALID_ANSWER", "MODEL_REFUSED"], "Unsafe, still wrong after one repair, or declined."),
    ]
    for i, (role, title, names, note) in enumerate(groups):
        y = 22 + i * 106
        f.arrow((158, 152), (190, 152), (212, y + 47), (236, y + 47), colour=ROLES[role][1])
        f.text(250, y + 22, title, 23, "start", ROLES[role][1])
        f.text(250 + f.measure(title, 23) + 18, y + 22, note, 18, "start", MUTED)
        x = 250
        for name in names:
            width = f.measure(name, 20) + 30
            f.box(x, y + 36, width, 40, role, radius=12)
            f.text(x + width / 2, y + 63, name, 20)
            x += width + 12
    f.save()


def agent_shapes():
    f = Figure("docs/images/agent-shapes", 1000, 876, "Five agents, five shapes: a loop, a workflow, an event-driven agent, one that remembers over weeks and one that follows the law from provision to provision")
    for i, (title, shape) in enumerate((("Research assistant", "the model picks the next step"),
                                        ("Stablecoin news desk", "code picks the next step"),
                                        ("Team Slack agent", "a message starts the work"))):
        x = 20 + i * 326
        f.box(x, 20, 308, 380, "plain")
        f.text(x + 154, 56, title, 26, colour=ROLES["agent"][1])
        f.text(x + 154, 382, shape, 21, colour=MUTED)
    f.icon("bubble", 48, 90, 0.9, "you")
    f.text(76, 168, "question", 18)
    f.icon("robot", 146, 88, 1.0, "agent")
    f.arrow((108, 116), (138, 116))
    for k, (name, icon) in enumerate((("Wikipedia", "book"), ("weather", "lens"), ("rates", "coin"))):
        f.icon(icon, 46 + k * 98, 216, 0.9, "outside")
        f.text(74 + k * 98, 292, name, 18)
        f.arrow((166 + k * 10, 152), (84 + k * 92, 208))
    f.arrow((212, 116), (242, 116))
    f.box(248, 94, 70, 46, "data", radius=8)
    f.text(283, 123, "answer", 18)
    f.text(174, 336, "loops until it can answer", 19)

    x = 346
    f.icon("doc", x + 22, 88, 0.95, "outside")
    f.text(x + 50, 168, "a day of news", 17)
    f.arrow((x + 88, 116), (x + 114, 116))
    f.box(x + 120, 88, 74, 56, "agent", radius=8)
    f.text(x + 157, 122, "digest", 20)
    f.arrow((x + 198, 116), (x + 222, 116))
    f.box(x + 228, 94, 62, 46, "safety", radius=8)
    f.text(x + 259, 123, "check", 18)
    f.arrow((x + 259, 144), (x + 259, 196))
    f.box(x + 64, 204, 226, 104, "data", radius=8)
    f.text(x + 177, 236, "up to 10 stories,", 19)
    f.text(x + 177, 262, "each with its topic", 19)
    f.text(x + 177, 288, "and its citations", 19)
    f.text(x + 154, 344, "on request, or daily in Slack", 18)

    x = 672
    f.icon("chats", x + 26, 86, 1.0, "you")
    f.text(x + 56, 168, "a message", 18)
    f.arrow((x + 92, 116), (x + 114, 116))
    f.box(x + 120, 88, 80, 56, "safety", radius=8)
    f.text(x + 160, 112, "for me?", 18)
    f.text(x + 160, 134, "(Jev)", 17, colour=MUTED)
    f.arrow((x + 204, 116), (x + 226, 116))
    f.icon("robot", x + 232, 88, 0.95, "agent")
    f.arrow((x + 260, 148), (x + 260, 200))
    f.icon("code", x + 234, 206, 0.85, "outside")
    f.text(x + 254, 284, "GitHub,\nread only", 18)
    f.arrow((x + 222, 232), (x + 176, 232))
    f.box(x + 22, 202, 148, 62, "data", radius=8)
    f.text(x + 96, 228, "one reply in the\nsame thread", 18)
    f.text(x + 106, 344, "or silence: not a question", 18)

    f.box(20, 416, 960, 224, "plain")
    f.text(174, 452, "Study coach", 26, colour=ROLES["agent"][1])
    f.text(806, 622, "time passes, and it remembers", 21, colour=MUTED)
    for x, day, text in ((50, "day 0", "teaches a concept"), (350, "day 5", "asks if you still know it"), (650, "day 31", "asks again, later each time")):
        f.icon("chats", x, 470, 0.9, "agent")
        f.text(x + 72, 492, day, 20, "start", ROLES["agent"][1])
        f.text(x + 72, 518, text, 18, "start")
    f.arrow((286, 498), (338, 498))
    f.arrow((596, 498), (638, 498))
    f.box(50, 556, 556, 62, "data", radius=8)
    f.icon("database", 66, 566, 0.7, "data")
    f.text(346, 594, "sessions, reviews, and what you said about yourself", 19)
    for x in (76, 376):
        f.arrow((x, 528), (x, 552))

    f.box(20, 656, 960, 200, "plain")
    f.text(174, 692, "Regulation assistant", 26, colour=ROLES["agent"][1])
    f.text(806, 838, "each step shows where to look next", 21, colour=MUTED)
    f.icon("bubble", 50, 722, 0.9, "you")
    f.text(78, 802, "question", 18)
    for x, icon, role, name in ((190, "lens", "agent", "search"), (330, "doc", "data", "Article 49"),
                                (470, "link", "agent", "refers to"), (610, "doc", "data", "Article 46")):
        f.icon(icon, x, 722, 0.9, role)
        f.text(x + 28, 802, name, 18)
        f.arrow((x - 60, 750), (x - 12, 750))
    f.arrow((678, 750), (726, 750))
    f.box(732, 726, 214, 50, "data", radius=8)
    f.text(839, 757, "an answer that cites both", 18)
    f.save()


def whole_picture():
    f = Figure("docs/images/whole-picture", 1000, 560, "Five agents stand on one platform, which talks to Claude and Grafana")
    f.icon("bubble", 52, 24, 0.9, "you")
    f.text(170, 58, "HTTP request", 20)
    f.icon("chats", 742, 24, 0.9, "you")
    f.text(836, 58, "Slack", 20)
    for x, icon, title, module in ((24, "lens", "Research\nassistant", "agents/research"),
                                   (217, "book", "Regulation\nassistant", "agents/regulation"),
                                   (410, "brain", "Study\ncoach", "agents/coach"),
                                   (603, "doc", "Stablecoin\nnews desk", "agents/newsdesk"),
                                   (796, "chats", "Team\nSlack agent", "agents/repodesk")):
        f.box(x, 116, 180, 92, "agent")
        f.icon(icon, x + 8, 134, 0.75, "agent")
        f.text(x + 114, 142, title, 18)
        f.text(x + 114, 194, module, 16, colour=MUTED)
        f.arrow((x + 90, 210), (x + 90, 244))
    f.arrow((114, 82), (114, 110))
    f.arrow((232, 52), (307, 52), (307, 110))
    f.arrow((307, 52), (500, 52), (500, 110))
    f.arrow((500, 52), (693, 52), (693, 110))
    f.arrow((872, 78), (872, 110))
    f.arrow((856, 110), (856, 78))
    f.arrow((752, 82), (752, 110))
    f.arrow((768, 110), (768, 82))
    f.box(24, 250, 952, 124, "safety")
    f.text(500, 282, "platform-core: built once, used by every agent", 24)
    for i, (icon, name) in enumerate((("hourglass", "run limits"), ("shield", "guards"), ("gauge", "fallback"),
                                      ("check", "answer checks"), ("doc", "prompts"), ("coin", "cost"), ("chart", "traces"))):
        x = 92 + i * 136
        f.icon(icon, x - 18, 296, 0.6, "safety")
        f.text(x, 360, name, 19)
    f.arrow((160, 378), (160, 420))
    f.arrow((840, 378), (840, 420))
    f.box(24, 428, 272, 108, "outside")
    f.icon("star", 40, 452, 0.9, "outside")
    f.text(190, 470, "Claude", 24)
    f.text(190, 502, "Opus, then Sonnet", 19)
    f.box(704, 428, 272, 108, "outside")
    f.icon("chart", 720, 452, 0.9, "outside")
    f.text(866, 470, "Grafana", 24)
    f.text(866, 502, "traces, cost, alerts", 19)
    f.box(320, 428, 360, 108, "outside")
    f.text(500, 462, "What the agents read and keep", 20)
    f.text(500, 490, "Wikipedia, weather, exchange rates,", 18)
    f.text(500, 514, "news, laws, a course, GitHub, Postgres", 18)
    f.arrow((500, 378), (500, 420), dash="6 6")
    f.save()


def road():
    f = Figure("docs/images/road", 1000, 400, "Thirteen agents as stops on a road: 1, 3, 4 and 5 are built, 2 is partly built, 6 to 13 are planned")
    stops = [("Research\nassistant", "lens"), ("Stablecoin\nnews desk", "doc"), ("Team\nSlack agent", "chats"),
             ("Regulation\nRAG", "book"), ("Study\ncoach", "brain"), ("Deep\nresearch", "lens"), ("Data\nanalyst", "chart"),
             ("Crypto MCP\nserver", "plug"), ("Investment\ncommittee", "people"), ("KYC\nonboarding", "shield"),
             ("Multimodal\nsupport", "image"), ("Issue-to-PR\ncoder", "code"), ("Platform\ncapstone", "layers")]
    places = [(74 + i * 142, 80) for i in range(7)] + [(926 - i * 142, 270) for i in range(6)]
    f.add(f'<path d="M74 80H926Q985 80 985 175Q985 270 926 270H216" fill="none" stroke="{MUTED}" '
          'stroke-width="3" stroke-dasharray="2 10" stroke-linecap="round"/>')
    for number, ((title, icon), (x, y)) in enumerate(zip(stops, places), 1):
        role = {1: "agent", 2: "data", 3: "agent", 4: "agent", 5: "agent"}.get(number, "plain")
        f.circle(x, y, 38, role)
        f.icon(icon, x - 20, y - 20, 0.67, role)
        f.add(f'<circle cx="{x + 30}" cy="{y - 30}" r="14" fill="{INK}"/>')
        f.text(x + 30, y - 24, str(number), 18, colour="#ffffff")
        f.text(x, y + 62, title, 19)
    for x, role, label in ((62, "agent", "built"), (152, "data", "partly built"), (296, "plain", "planned")):
        f.circle(x, 376, 9, role)
        f.text(x + 18, 382, label, 19, "start")
    f.save()


def one_trace():
    f = Figure("docs/images/one-trace", 1000, 420, "One run leaves a trace, metrics, a summary line and masked payload records, joined by IDs")
    f.icon("robot", 40, 130, 1.5, "agent")
    f.text(85, 250, "one run", 22)
    f.arrow((150, 172), (196, 172))
    rows = [("chart", "Trace", "every call and tool, in order, with its time", "Where did the 9 seconds go?"),
            ("gauge", "Metrics", "runs, outcomes, steps, tokens, dollars", "Are we getting worse or dearer?"),
            ("doc", "Summary line", "one line of JSON in the log", "What happened in that one run?"),
            ("shield", "Payloads", "prompts and replies, personal data masked", "What did Claude actually read?")]
    for i, (icon, title, note, question) in enumerate(rows):
        y = 24 + i * 92
        role = "safety" if icon == "shield" else "agent"
        f.box(210, y, 430, 78, role)
        f.icon(icon, 224, y + 14, 0.82, role)
        f.text(290, y + 34, title, 23, "start")
        f.text(290, y + 60, note, 18, "start", MUTED)
        f.arrow((646, y + 39), (684, y + 39))
        f.text(700, y + 46, question, 20, "start", ROLES["you"][1])
    f.text(500, 407, "Trace, summary line and payloads share one trace ID, so you can step from one to the next.", 19, colour=MUTED)
    f.save()


def checks():
    f = Figure("docs/images/checks", 1000, 350, "Two free gates test the code with replayed replies, and evals measure the real model")
    columns = [("make fast", "after every change", "agent", "Is the code right?", "unit tests,\narchitecture rules", "free"),
               ("make check", "before every merge", "agent", "Does the whole agent work?", "real replies, recorded\nonce and replayed", "free"),
               ("evals", "when a prompt, model\nor tool changes", "data", "Are the answers good?", "the real model,\na pass mark, a cost cap", "costs money")]
    for i, (title, when, role, question, how, price) in enumerate(columns):
        x = 24 + i * 326
        f.box(x, 24, 300, 264, role)
        f.text(x + 150, 64, title, 28)
        f.text(x + 150, 94, when, 18, colour=MUTED)
        f.text(x + 150, 158, question, 22)
        f.text(x + 150, 202, how, 19)
        f.text(x + 150, 268, price, 20, colour=ROLES["fail" if i == 2 else "agent"][1])
        if i < 2:
            f.arrow((x + 303, 156), (x + 323, 156))
    f.text(500, 326, "A test says yes or no. A model is never that simple, so an eval gives a score.", 20, colour=MUTED)
    f.save()


def hexagon():
    f = Figure("docs/images/inside-an-agent", 1000, 370, "Inside an agent: entry points and adapters surround a domain without AI libraries")
    f.box(330, 34, 340, 268, "agent")
    f.text(500, 74, "domain", 28)
    f.text(500, 106, "the rules, no AI library", 19, colour=MUTED)
    for i, name in enumerate(("what a valid answer is", "what a run may spend", "what to say on failure")):
        f.labelled(364, 126 + i * 54, 272, 42, name)
    f.box(30, 84, 210, 168, "you")
    f.text(135, 122, "application", 25)
    f.text(135, 164, "HTTP controllers,\nSlack events", 20)
    f.arrow((246, 168), (324, 168))
    f.text(286, 154, "calls", 18)
    f.box(760, 84, 210, 168, "outside")
    f.text(865, 122, "infrastructure", 25)
    f.text(865, 164, "Claude, GitHub,\nPostgres, Slack", 20)
    f.arrow((754, 168), (676, 168))
    f.text(714, 154, "plugs in", 18)
    f.text(500, 342, "The arrows only point inwards. If the domain imports Spring AI, the build fails.", 21, colour=ROLES["safety"][1])
    f.save()


def why():
    def loop(f, x, y):
        f.robot(x + 22, y + 84, 1.05)
        f.icon("book", x + 200, y + 92, 1.4, "outside")
        f.arrow((x + 112, y + 118), (x + 192, y + 118))
        f.arrow((x + 192, y + 150), (x + 112, y + 150))
        f.text(x + 152, y + 106, "asks", 20)
        f.text(x + 152, y + 178, "reads", 20)

    def alone(f, x, y):
        f.robot(x + 112, y + 82, 1.05, "sad")
        f.icon("coin", x + 30, y + 50, 0.9, "data")
        f.text(x + 58, y + 130, "spends", 20, colour=ROLES["fail"][1])
        f.icon("hourglass", x + 232, y + 50, 0.9, "safety")
        f.text(x + 258, y + 130, "never stops", 20, colour=ROLES["fail"][1])
        f.say(x + 78, y + 22, 156, 40, "obey me, robot!", (x + 150, y + 80), "fail", 20)

    def leash(f, x, y):
        f.box(x + 24, y + 36, 264, 170, "safety", "9 7")
        f.robot(x + 44, y + 78)
        for i, (icon, name) in enumerate((("shield", "guards"), ("hourglass", "limits"), ("chart", "a trace"))):
            f.icon(icon, x + 158, y + 50 + i * 50, 0.62, "safety")
            f.text(x + 206, y + 76 + i * 50, name, 21, "start")

    strip("docs/images/why-a-platform", "Why agents need a platform: a loop left alone spends, never stops and obeys strangers",
          ("An agent is a loop:\nask, read, ask again.", loop), ("Left alone, a loop can\nget into trouble.", alone),
          ("So AgentLab builds the\nleash, once, for all agents.", leash))


FIGURES = (why, whole_picture, safety_rails, outcomes, one_trace, checks, hexagon, agent_shapes, road)
