"""The comic strips of the team Slack agent's README."""

from sketch import MUTED, ROLES, strip

IMAGES = "agents/repodesk/docs/images/"
GREEN, RED, AMBER, PURPLE = (ROLES[role][1] for role in ("agent", "fail", "safety", "outside"))


def question():
    def ask(f, x, y):
        f.person(x + 24, y + 98)
        f.say(x + 74, y + 26, 224, 70, "How many items fit\nin one order?", (x + 80, y + 122), "you", 23)

    def waits(f, x, y):
        f.robot(x + 24, y + 86, 1.1)
        f.paper(x + 132, y + 52, 164, 52, "How many items...", "you", 20)
        f.icon("hourglass", x + 136, y + 116, 0.8, "safety")
        f.text(x + 190, y + 148, "on it", 22, "start", AMBER)

    def opens(f, x, y):
        f.robot(x + 12, y + 92)
        f.box(x + 104, y + 36, 194, 128, "outside")
        f.text(x + 201, y + 66, "CheckoutLimits.java", 18, colour=PURPLE)
        f.paper(x + 116, y + 82, 170, 40, "MAX_ITEMS = 40", "data", 21)
        f.icon("lens", x + 226, y + 130, 1.1, "agent")

    def why(f, x, y):
        f.robot(x + 12, y + 92, 1.0, "flat")
        f.say(x + 66, y + 24, 110, 50, "Why 40?", (x + 72, y + 104), "agent", 22)
        for i, name in enumerate(("docs", "README")):
            f.paper(x + 130, y + 96 + i * 52, 106, 42, name, "outside", 20)
            f.icon("cross", x + 250, y + 102 + i * 52, 0.5, "fail")

    def check(f, x, y):
        f.icon("shield", x + 34, y + 54, 1.8, "safety")
        for i, name in enumerate(("source 2", "source 3")):
            f.paper(x + 160, y + 62 + i * 56, 96, 42, name, "outside", 20)
            f.icon("check", x + 264, y + 66 + i * 56, 0.55, "agent")

    def replies(f, x, y):
        f.robot(x + 10, y + 100, 0.92)
        f.say(x + 92, y + 22, 208, 172, "40 at most.\n\nThe code gives\nno reason for it.\n\nSources: 2 links", (x + 80, y + 132), "data", 21)

    strip(IMAGES + "one-question", "One question in six panels, from a Slack message to an answer with links",
          ("Someone asks in Slack.", ask), ("The agent marks it:\nI am looking.", waits), ("It opens the code\nand finds the number.", opens),
          ("It looks for the reason too.\nNobody wrote one down.", why), ("Code checks that it\nreally read its sources.", check),
          ("One reply, in the thread,\nin plain words.", replies))


def manners():
    def yes(f, x, y):
        f.person(x + 14, y + 44, 0.7)
        f.say(x + 72, y + 40, 226, 40, "How many items fit in one order?", (x + 58, y + 64), "you", 17)
        f.robot(x + 206, y + 92)
        f.say(x + 52, y + 112, 132, 52, "40 at most.", (x + 206, y + 140), "data", 23)

    def maybe(f, x, y):
        f.paper(x + 40, y + 30, 232, 46, "hmm, is this one for me?", "you", 21)
        f.icon("eyes", x + 52, y + 82, 0.9, "safety")
        f.text(x + 80, y + 156, "the agent", 18, colour=GREEN)
        f.text(x + 146, y + 120, "+", 34)
        f.icon("eyes", x + 186, y + 82, 0.9, "you")
        f.text(x + 214, y + 156, "you", 18, colour=ROLES["you"][1])
        f.text(x + 156, y + 190, "= it answers", 21, colour=GREEN)

    def no(f, x, y):
        f.person(x + 14, y + 44, 0.7)
        f.say(x + 72, y + 30, 226, 56, "Shall we get lunch\nat half past twelve?", (x + 58, y + 64), "you")
        f.robot(x + 206, y + 92, 1.0, "flat")
        f.text(x + 120, y + 152, "...", 44, colour=MUTED)

    strip(IMAGES + "when-it-speaks", "The agent answers a question, offers when unsure and stays out of small talk",
          ("A question for it?\nIt answers.", yes), ("Not sure? It adds eyes.\nAdd yours, and it answers.", maybe),
          ("Lunch plans?\nIt stays out of it.", no))


def crash():
    def saves(f, x, y):
        f.robot(x + 16, y + 88, 1.05)
        f.icon("database", x + 128, y + 40, 1.4, "safety")
        f.paper(x + 220, y + 60, 78, 44, "ID 42", "data", 21)
        f.text(x + 208, y + 176, "first this,\nthen \"got it\"", 20, colour=AMBER)

    def stops(f, x, y):
        f.robot(x + 26, y + 88, 1.05, "asleep")
        f.icon("bolt", x + 150, y + 44, 2.0, "fail")

    def wakes(f, x, y):
        f.robot(x + 14, y + 92)
        f.say(x + 98, y + 30, 200, 60, "ID 42: did I\nanswer that one?", (x + 88, y + 124), "agent", 21)
        f.paper(x + 120, y + 112, 170, 38, "reply there: done", "agent", 19)
        f.paper(x + 120, y + 160, 170, 38, "no reply: start over", "safety", 19)

    strip(IMAGES + "it-forgets-nothing", "The agent saves the ID of a message first, so a crash loses no question",
          ("It notes the message\nbefore it does anything.", saves), ("Then the power goes out.\nOr someone restarts it.", stops),
          ("It wakes up, reads the note\nand does not answer twice.", wakes))


def words():
    def door(f, x, y):
        f.icon("shield", x + 170, y + 54, 1.9, "safety")
        f.paper(x + 18, y + 80, 120, 60, "password:\n*****", "fail", 20)
        f.arrow((x + 142, y + 110), (x + 168, y + 110), colour=RED)
        f.icon("cross", x + 60, y + 150, 0.6, "fail")

    def models(f, x, y):
        f.paper(x + 18, y + 94, 90, 50, "message", "you", 20)
        f.arrow((x + 112, y + 112), (x + 146, y + 80))
        f.arrow((x + 112, y + 126), (x + 146, y + 158))
        f.paper(x + 152, y + 46, 144, 62, "Jev (TypeSafe):\nis it a question?", "outside", 19)
        f.paper(x + 152, y + 130, 144, 62, "Claude (Anthropic):\nthe answer", "outside", 18)

    def notes(f, x, y):
        f.icon("database", x + 30, y + 52, 1.8, "safety")
        for i, (text, mark, role) in enumerate((("IDs", "check", "agent"), ("cost", "check", "agent"), ("your text", "cross", "fail"))):
            f.icon(mark, x + 164, y + 54 + i * 48, 0.5, role)
            f.text(x + 204, y + 76 + i * 48, text, 22, "start")

    strip(IMAGES + "where-words-go", "What happens to the words people write in the channel",
          ("A password or an attack\nstops at the door.", door), ("The rest leaves Slack: to Jev,\nthen maybe to Claude.", models),
          ("Its own notebook holds\nno word of yours.", notes))


def purse():
    def coins(f, x, y):
        f.icon("jar", x + 100, y + 70, 1.9, "safety")
        for left, top in ((128, 128), (164, 128), (146, 100)):
            f.icon("coin", x + left, y + top, 0.55, "data")
        f.icon("coin", x + 144, y + 26, 0.55, "data")
        f.text(x + 236, y + 54, "+ some cents", 20, colour=MUTED)

    def full(f, x, y):
        f.robot(x + 16, y + 92, 1.0, "sad")
        f.say(x + 92, y + 30, 206, 84, "I have spent what I\nmay spend in one day.", (x + 92, y + 130), "fail", 20)
        f.text(x + 206, y + 170, "$20", 34, colour=RED)

    def sleeps(f, x, y):
        f.robot(x + 40, y + 90, 1.0, "asleep")
        f.text(x + 136, y + 92, "z", 24, colour=MUTED)
        f.text(x + 154, y + 72, "z", 32, colour=MUTED)
        f.icon("moon", x + 206, y + 40, 1.1, "data")
        f.text(x + 224, y + 160, "until 00:00\nUTC", 22)

    strip(IMAGES + "the-purse", "Spending adds up to a daily cap, and then the agent sleeps until midnight UTC",
          ("Each answer costs\na little.", coins), ("At $20 it says so once\nin a channel, and stops.", full),
          ("It sleeps. Tomorrow\nit counts from zero.", sleeps))


FIGURES = (question, manners, crash, words, purse)
