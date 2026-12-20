"""Draws the README's hand-drawn figures as SVG, with the text as outlines so no font is needed to view them.

uv run --with fonttools python docs/images/figures.py <PatrickHand-Regular.ttf>

Font: Patrick Hand (SIL Open Font License), https://fonts.google.com/specimen/Patrick+Hand
"""

import math
import pathlib
import random
import sys

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

FONT = TTFont(sys.argv[1])
GLYPHS, CMAP, UNITS = FONT.getGlyphSet(), FONT.getBestCmap(), FONT["head"].unitsPerEm
OUT = pathlib.Path(__file__).parent
INK, MUTED, PAPER = "#1d2226", "#5b646c", "#fbfbf8"
# One colour for one kind of thing, in every figure.
ROLES = {
    "you": ("#dbe8fa", "#2f6db8"),
    "agent": ("#dcefe1", "#2c8048"),
    "safety": ("#fbecd2", "#a96a0c"),
    "outside": ("#ebe3f7", "#6f47ad"),
    "data": ("#fff2a8", "#8a7400"),
    "fail": ("#f9dcd8", "#b8382b"),
    "plain": ("#ffffff", "#3a4248"),
}
ICONS = {
    "bubble": "M10 8H50Q56 8 56 14V36Q56 42 50 42H26L14 54V42H10Q4 42 4 36V14Q4 8 10 8Z",
    "shield": "M30 5L51 12V28Q51 46 30 56Q9 46 9 28V12ZM20 30L27 38L41 21",
    "hourglass": "M12 6H48M12 54H48M16 8H44Q44 22 30 30Q44 38 44 52H16Q16 38 30 30Q16 22 16 8Z",
    "gauge": "M6 44Q6 14 30 14Q54 14 54 44ZM30 44L44 24",
    "book": "M30 14Q18 8 5 12V50Q18 46 30 52ZM30 14Q42 8 55 12V50Q42 46 30 52ZM36 20Q43 17 50 18M36 28Q43 25 50 26",
    "doc": "M13 5H39L49 15V56H13ZM39 5V15H49M19 24H43M19 32H43M19 40H35",
    "robot": "M30 4V11M18 11H42Q51 11 51 20V36Q51 45 42 45H18Q9 45 9 36V20Q9 11 18 11ZM22 23V29M38 23V29M23 37Q30 41 37 37M18 45V55M42 45V55",
    "chats": "M8 4H44Q49 4 49 9V25Q49 30 44 30H22L12 39V30H8Q3 30 3 25V9Q3 4 8 4ZM26 48H50V57L40 48M58 43V29Q58 24 53 24H49M58 43Q58 48 53 48",
    "chart": "M7 6V54H56M13 52V34H22V52M27 52V22H36V52M41 52V12H50V52",
    "lens": "M41 25A16 16 0 1 1 9 25A16 16 0 1 1 41 25ZM37 37L53 53",
    "coin": "M51 30A21 21 0 1 1 9 30A21 21 0 1 1 51 30ZM37 22Q24 17 24 25Q24 30 31 30Q38 31 37 37Q34 43 23 38M30 15V45",
    "star": "M30 8V52M8 30H52M14 14L46 46M46 14L14 46",
    "check": "M8 32L24 48L52 14",
    "cross": "M14 14L46 46M46 14L14 46",
    "layers": "M30 10L54 20L30 30L6 20ZM6 31L30 41L54 31M6 42L30 52L54 42",
    "brain": "M30 8Q14 4 12 18Q2 26 10 36Q10 50 24 50L30 54L36 50Q50 50 50 36Q58 26 48 18Q46 4 30 8ZM30 8V54",
    "code": "M20 16L6 30L20 44M40 16L54 30L40 44M34 10L26 50",
    "plug": "M20 6V20M40 6V20M12 20H48V30Q48 42 30 42Q12 42 12 30ZM30 42V56",
    "people": "M28 18A8 8 0 1 1 12 18A8 8 0 1 1 28 18ZM48 18A8 8 0 1 1 32 18A8 8 0 1 1 48 18ZM6 50Q6 32 20 32Q30 32 30 50ZM30 50Q30 32 42 32Q54 32 54 50Z",
    "image": "M6 10H54V50H6ZM6 44L22 26L34 40L42 32L54 44",
}


class Figure:
    def __init__(self, name, width, height, label):
        self.name, self.label, self.width, self.height = name, label, width, height
        self.parts, self.rand = [], random.Random(name)

    def add(self, markup):
        self.parts.append(markup)

    def jitter(self, amount=1.3):
        return self.rand.uniform(-amount, amount)

    def stroke(self, points, colour=INK, width=2, dash=None, closed=False):
        for pass_width in (width, width * 0.45):
            moved = [(x + self.jitter(), y + self.jitter()) for x, y in points]
            path = "M" + "L".join(f"{x:.1f} {y:.1f}" for x, y in moved) + ("Z" if closed else "")
            extra = f' stroke-dasharray="{dash}"' if dash else ""
            self.add(f'<path d="{path}" fill="none" stroke="{colour}" stroke-width="{pass_width:.1f}" '
                     f'stroke-linecap="round" stroke-linejoin="round"{extra}/>')

    def box(self, x, y, w, h, role="plain", dash=None, radius=14):
        fill, line = ROLES[role]
        points = []
        for cx, cy, start in ((x + w - radius, y + radius, -90), (x + w - radius, y + h - radius, 0),
                              (x + radius, y + h - radius, 90), (x + radius, y + radius, 180)):
            for step in range(4):
                angle = math.radians(start + 30 * step)
                points.append((cx + radius * math.cos(angle), cy + radius * math.sin(angle)))
        if not dash:
            self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}"/>')
        self.stroke(points, line, 2.2, dash, closed=True)

    def circle(self, cx, cy, r, role="plain"):
        fill, line = ROLES[role]
        self.add(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"/>')
        self.stroke([(cx + r * math.cos(a * math.pi / 14), cy + r * math.sin(a * math.pi / 14)) for a in range(28)],
                    line, 2.2, closed=True)

    def icon(self, name, x, y, scale=1.0, role="agent"):
        fill, line = ROLES[role]
        body = ICONS[name]
        filled = name not in ("star", "check", "cross", "code")
        self.add(f'<g transform="translate({x} {y}) scale({scale})" stroke="{line}" stroke-linecap="round" '
                 f'stroke-linejoin="round"><path d="{body}" fill="{fill if filled else "none"}" '
                 f'stroke-width="{2.6 if filled else 4}"/><path d="{body}" fill="none" stroke-width="1" opacity=".5" '
                 f'transform="translate(.8 -.6)"/></g>')

    @staticmethod
    def measure(text, size):
        return sum(GLYPHS[CMAP[ord(c)]].width for c in text) * size / UNITS

    def text(self, x, y, text, size=20, anchor="middle", colour=INK):
        for number, line in enumerate(text.split("\n")):
            width, scale = self.measure(line, size), size / UNITS
            at = x - {"start": 0, "middle": width / 2, "end": width}[anchor]
            pen = SVGPathPen(GLYPHS, ntos=lambda v: f"{v:.1f}".rstrip("0").rstrip("."))
            for char in line:
                glyph = GLYPHS[CMAP[ord(char)]]
                glyph.draw(TransformPen(pen, (scale, 0, 0, -scale, at, y + number * size * 1.18)))
                at += glyph.width * scale
            self.add(f'<path d="{pen.getCommands()}" fill="{colour}"/>')

    def arrow(self, *points, colour=INK, dash=None):
        self.stroke(points, colour, 2.2, dash)
        (x0, y0), (x1, y1) = points[-2:]
        angle = math.atan2(y1 - y0, x1 - x0)
        head = [(x1 - 12 * math.cos(angle + s), y1 - 12 * math.sin(angle + s)) for s in (0.45, -0.45)]
        self.stroke([head[0], (x1, y1), head[1]], colour, 2.2)

    def save(self):
        (OUT / f"{self.name}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.width} {self.height}" role="img" '
            f'aria-label="{self.label}"><rect width="{self.width}" height="{self.height}" rx="16" fill="{PAPER}"/>'
            + "".join(self.parts) + "</svg>\n", encoding="utf-8")


def big_idea():
    f = Figure("big-idea", 1000, 340, "A question goes into a fenced loop and a cited answer comes out")
    f.icon("bubble", 40, 88, 2.2, "you")
    f.text(106, 160, "?", 52)
    f.text(112, 246, "When was the Lisbon\nOceanarium opened?", 21)
    f.arrow((200, 145), (282, 145))
    f.box(300, 42, 400, 236, "safety", dash="9 7")
    f.text(500, 310, "limits and guards, in code", 21, colour=ROLES["safety"][1])
    f.icon("robot", 340, 100, 1.5, "agent")
    f.text(385, 216, "Claude decides", 20)
    f.icon("book", 572, 104, 1.4, "outside")
    f.text(614, 216, "tools look it up", 20)
    f.arrow((440, 126), (560, 126))
    f.text(500, 114, "asks", 19)
    f.arrow((560, 164), (440, 164))
    f.text(500, 190, "reads", 19)
    f.text(500, 76, "a loop...", 23, colour=ROLES["agent"][1])
    f.text(500, 256, "...on a leash", 23, colour=ROLES["safety"][1])
    f.arrow((716, 145), (772, 145))
    f.box(784, 62, 190, 92, "data", radius=8)
    f.text(879, 100, "22 May 1998.", 24)
    f.text(879, 132, "source: Wikipedia", 19)
    f.box(784, 178, 190, 92, "plain", radius=8)
    f.icon("chart", 796, 196, 0.85, "agent")
    f.text(912, 216, "and a trace:\n3 steps, 1 cent", 19)
    f.save()


def one_question():
    f = Figure("one-question", 1000, 400, "Three model calls and one check by code turn the question into a cited answer")
    panels = [
        ("1", "Search", "robot", "agent", 'wiki_search\n"Lisbon Oceanarium"', "outside", "Claude cannot browse.\nIt asks for a tool."),
        ("2", "Read", "book", "outside", 'wiki_page\n"Lisbon Oceanarium"', "outside", "The article becomes\nsource 0."),
        ("3", "Answer", "bubble", "agent", "final_answer\ncitations: [0]", "data", '"...opened on\n22 May 1998."'),
        ("4", "Check", "shield", "safety", "was source 0\nfetched? yes", "safety", "Code checks it,\nnot the model."),
    ]
    for i, (number, title, icon, role, call, call_role, note) in enumerate(panels):
        x = 24 + i * 244
        f.box(x, 24, 220, 270, "plain")
        f.circle(x + 28, 54, 16, "plain")
        f.text(x + 28, 61, number, 21)
        f.text(x + 56, 62, title, 26, "start", ROLES[role][1])
        f.icon(icon, x + 78, 80, 1.05, role)
        f.box(x + 14, 156, 192, 62, call_role, radius=8)
        f.text(x + 110, 182, call, 19)
        f.text(x + 110, 248, note, 19)
        if i < 3:
            f.arrow((x + 222, 120), (x + 242, 120))
    f.text(24, 336, "Claude reads:", 20, "start", MUTED)
    for i, tokens in enumerate((2414, 2536, 2734)):
        x = 134 + i * 244
        f.text(x + (36 if i == 0 else 0), 336, f"{tokens:,} tokens", 21)
    f.text(866, 336, "0 tokens", 21)
    f.text(500, 376, "Every call sends the whole conversation again, so long runs cost more. Most of it comes from the cache.", 19, colour=MUTED)
    f.save()


def safety_rails():
    f = Figure("safety-rails", 1000, 350, "Every model call passes a guard, a budget, a cost meter and a fallback on its way to Claude")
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
    f = Figure("outcomes", 1000, 350, "One run ends in exactly one of nine outcomes")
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


def three_agents():
    f = Figure("three-agents", 1000, 420, "Three agents, three shapes: a loop, a workflow and an event-driven agent")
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
    f.text(x + 154, 344, "the first of six variants to compare", 18)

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
    f.save()


def whole_picture():
    f = Figure("whole-picture", 1000, 560, "Three agents stand on one platform, which talks to Claude and Grafana")
    f.icon("bubble", 52, 24, 0.9, "you")
    f.text(170, 58, "HTTP request", 20)
    f.icon("chats", 742, 24, 0.9, "you")
    f.text(850, 58, "Slack thread", 20)
    for x, icon, title, module in ((24, "lens", "Research assistant", "agents/research"),
                                   (352, "doc", "Stablecoin news desk", "agents/newsdesk"),
                                   (680, "chats", "Team Slack agent", "agents/repodesk")):
        f.box(x, 116, 296, 92, "agent")
        f.icon(icon, x + 14, 136, 0.85, "agent")
        f.text(x + 178, 156, title, 22)
        f.text(x + 178, 186, module, 18, colour=MUTED)
        f.arrow((x + 148, 210), (x + 148, 244))
    f.arrow((170, 74), (170, 110))
    f.arrow((232, 52), (500, 52), (500, 110))
    f.arrow((828, 78), (828, 110))
    f.arrow((812, 110), (812, 78))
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
    f.text(500, 514, "news corpus, GitHub, Postgres", 18)
    f.arrow((500, 378), (500, 420), dash="6 6")
    f.save()


def road():
    f = Figure("road", 1000, 400, "Thirteen agents as stops on a road: 1 and 3 are built, 2 is partly built, 4 to 13 are planned")
    stops = [("Research\nassistant", "lens"), ("Stablecoin\nnews desk", "doc"), ("Team\nSlack agent", "chats"),
             ("Regulation\nRAG", "book"), ("Study\ncoach", "brain"), ("Deep\nresearch", "lens"), ("Data\nanalyst", "chart"),
             ("Crypto MCP\nserver", "plug"), ("Investment\ncommittee", "people"), ("KYC\nonboarding", "shield"),
             ("Multimodal\nsupport", "image"), ("Issue-to-PR\ncoder", "code"), ("Platform\ncapstone", "layers")]
    places = [(74 + i * 142, 80) for i in range(7)] + [(926 - i * 142, 270) for i in range(6)]
    f.add(f'<path d="M74 80H926Q985 80 985 175Q985 270 926 270H216" fill="none" stroke="{MUTED}" '
          'stroke-width="3" stroke-dasharray="2 10" stroke-linecap="round"/>')
    for number, ((title, icon), (x, y)) in enumerate(zip(stops, places), 1):
        role = {1: "agent", 2: "data", 3: "agent"}.get(number, "plain")
        f.circle(x, y, 38, role)
        f.icon(icon, x - 20, y - 20, 0.67, role)
        f.add(f'<circle cx="{x + 30}" cy="{y - 30}" r="14" fill="{INK}"/>')
        f.text(x + 30, y - 24, str(number), 18, colour="#ffffff")
        f.text(x, y + 62, title, 19)
    for x, role, label in ((62, "agent", "built"), (152, "data", "partly built"), (296, "plain", "planned")):
        f.circle(x, 376, 9, role)
        f.text(x + 18, 382, label, 19, "start")
    f.save()


for draw in (big_idea, one_question, safety_rails, outcomes, three_agents, whole_picture, road):
    draw()
