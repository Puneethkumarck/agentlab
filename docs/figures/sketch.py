"""A small toolkit for the READMEs' hand-drawn figures: boxes, arrows, icons and text as outlines.

Font: Patrick Hand (SIL Open Font License), https://fonts.google.com/specimen/Patrick+Hand
"""

import math
import pathlib
import random
import sys

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTFont

FONT = TTFont(sys.argv[1])
GLYPHS, CMAP, UNITS = FONT.getGlyphSet(), FONT.getBestCmap(), FONT["head"].unitsPerEm
ROOT = pathlib.Path(__file__).parents[2]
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
    "jar": "M16 6H44V14H16ZM18 14Q8 20 8 30V48Q8 56 16 56H44Q52 56 52 48V30Q52 20 42 14Z",
    "moon": "M38 6Q16 10 16 32Q16 52 40 54Q10 64 6 34Q6 8 38 6Z",
    "eyes": "M27 30A11 17 0 1 1 5 30A11 17 0 1 1 27 30ZM55 30A11 17 0 1 1 33 30A11 17 0 1 1 55 30ZM18 34V40M46 34V40",
    "database": "M8 14Q8 6 30 6Q52 6 52 14V46Q52 54 30 54Q8 54 8 46ZM8 14Q8 22 30 22Q52 22 52 14M8 30Q8 38 30 38Q52 38 52 30",
    "bolt": "M34 4L12 34H27L22 56L48 24H32Z",
    "cloud": "M16 46Q4 46 5 35Q6 26 16 26Q18 12 32 13Q44 14 45 26Q56 27 55 37Q54 46 44 46Z",
    "pencil": "M10 50L14 36L42 8L52 18L24 46ZM36 14L46 24",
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
    def __init__(self, path, width, height, label):
        self.path, self.label, self.width, self.height = path, label, width, height
        self.glyphs = {}
        self.hatches = {}
        self.parts, self.rand = [], random.Random(path)

    def add(self, markup):
        self.parts.append(markup)

    def hatch(self, role):
        self.hatches[role] = (
            f'<pattern id="h-{role}" width="7" height="7" patternUnits="userSpaceOnUse" patternTransform="rotate(-40)">'
            f'<path d="M0 0V7" stroke="{ROLES[role][1]}" stroke-width="1.2" opacity=".35"/></pattern>')
        return f"h-{role}"

    def shade(self, x, y, w, h, role, radius=12):
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="url(#{self.hatch(role)})"/>')

    def fits(self, text, size, width):
        widest = max(self.measure(line, size) for line in text.split("\n"))
        if widest > width:
            raise ValueError(f"{self.path}: {text!r} is {widest:.0f} wide, {width:.0f} available")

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
        filled = name not in ("star", "check", "cross", "code", "link")
        hatch = f'<path d="{body}" fill="url(#{self.hatch(role)})" stroke="none"/>' if filled else ""
        self.add(f'<g transform="translate({x} {y}) scale({scale})" stroke="{line}" stroke-linecap="round" '
                 f'stroke-linejoin="round"><path d="{body}" fill="{fill if filled else "none"}" '
                 f'stroke-width="{2.6 if filled else 4}"/>{hatch}<path d="{body}" fill="none" stroke-width="1" opacity=".5" '
                 f'transform="translate(.8 -.6)"/></g>')

    @staticmethod
    def measure(text, size):
        return sum(GLYPHS[CMAP[ord(c)]].width for c in text) * size / UNITS

    def glyph(self, char):
        if char not in self.glyphs:
            pen = SVGPathPen(GLYPHS, ntos=lambda v: str(round(v)))
            GLYPHS[CMAP[ord(char)]].draw(pen)
            self.glyphs[char] = (f"g{ord(char):x}", pen.getCommands())
        return self.glyphs[char][0]

    def text(self, x, y, text, size=20, anchor="middle", colour=INK):
        for number, line in enumerate(text.split("\n")):
            width, scale = self.measure(line, size), size / UNITS
            at = x - {"start": 0, "middle": width / 2, "end": width}[anchor]
            uses, offset = [], 0
            for char in line:
                if char != " ":
                    uses.append(f'<use href="#{self.glyph(char)}" x="{offset}"/>')
                offset += GLYPHS[CMAP[ord(char)]].width
            self.add(f'<g fill="{colour}" transform="matrix({scale:.5f} 0 0 {-scale:.5f} {at:.1f} '
                     f'{y + number * size * 1.18:.1f})">{"".join(uses)}</g>')

    def title(self, text, colour=INK):
        self.text(28, 42, text, 25, "start", colour)

    def labelled(self, x, y, w, h, text, role="plain", size=19, dash=None):
        self.box(x, y, w, h, role, dash, radius=9)
        lines = text.count("\n") + 1
        self.text(x + w / 2, y + h / 2 + size * 0.34 - (lines - 1) * size * 0.59, text, size)

    def arrow(self, *points, colour=INK, dash=None):
        self.stroke(points, colour, 2.2, dash)
        (x0, y0), (x1, y1) = points[-2:]
        angle = math.atan2(y1 - y0, x1 - x0)
        head = [(x1 - 12 * math.cos(angle + s), y1 - 12 * math.sin(angle + s)) for s in (0.45, -0.45)]
        self.stroke([head[0], (x1, y1), head[1]], colour, 2.2)

    def robot(self, x, y, scale=1.0, mood="happy"):
        """About 80 wide and 110 high at scale 1."""
        line, at = ROLES["agent"][1], lambda px, py: (x + px * scale, y + py * scale)
        self.stroke([at(40, 2), at(40, 14)], line, 2.4)
        self.box(x + 8 * scale, y + 14 * scale, 64 * scale, 46 * scale, "agent", radius=12 * scale)
        self.shade(x + 8 * scale, y + 14 * scale, 64 * scale, 46 * scale, "agent", 12 * scale)
        self.box(x + 18 * scale, y + 64 * scale, 44 * scale, 30 * scale, "agent", radius=8 * scale)
        for px in (28, 52):
            self.stroke([at(px, 94), at(px, 108)], line, 2.4)
            if mood == "asleep":
                self.stroke([at(px - 5, 34), at(px, 37), at(px + 5, 34)], INK, 2)
            else:
                cx, cy = at(px, 33)
                self.add(f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{3.6 * scale:.1f}" fill="{INK}"/>')
        mouth = {"happy": [(30, 45), (35, 50), (45, 50), (50, 45)], "sad": [(30, 51), (35, 46), (45, 46), (50, 51)]}
        self.stroke([at(*point) for point in mouth.get(mood, [(32, 48), (48, 48)])], INK, 2)
        arms = {"happy": ((6, 60), (74, 60)), "sad": ((8, 92), (72, 92))}.get(mood, ((4, 82), (76, 82)))
        self.stroke([at(18, 72), at(*arms[0])], line, 2.4)
        self.stroke([at(62, 72), at(*arms[1])], line, 2.4)

    def person(self, x, y, scale=1.0, role="you"):
        """About 60 wide and 100 high at scale 1."""
        fill, line = ROLES[role]
        body = "M6 98Q4 52 30 52Q56 52 54 98Z"
        self.add(f'<g transform="translate({x} {y}) scale({scale})"><path d="{body}" fill="{fill}" stroke="{line}" '
                 f'stroke-width="2.4" stroke-linejoin="round"/><path d="{body}" fill="url(#{self.hatch(role)})"/></g>')
        self.circle(x + 30 * scale, y + 26 * scale, 20 * scale, role)
        for px in (23, 37):
            self.add(f'<circle cx="{x + px * scale:.1f}" cy="{y + 24 * scale:.1f}" r="{2.4 * scale:.1f}" fill="{INK}"/>')
        self.stroke([(x + px * scale, y + py * scale) for px, py in ((23, 33), (30, 37), (37, 33))], INK, 1.8)

    def say(self, x, y, w, h, text, tail, role="plain", size=19):
        """A speech bubble; tail is the point the bubble speaks from."""
        fill, line = ROLES[role]
        self.fits(text, size, w - 12)
        self.box(x, y, w, h, role, radius=14)
        tx, ty = tail
        if ty > y + h:
            base = [(min(max(tx - 8, x + 16), x + w - 34), y + h - 1), (min(max(tx + 10, x + 34), x + w - 16), y + h - 1)]
        else:
            side = x if tx < x else x + w
            middle = min(max(ty, y + 16), y + h - 16)
            base = [(side, middle - 8), (side, middle + 8)]
        (ax, ay), (bx, by) = base
        self.add(f'<path d="M{ax} {ay}L{tx} {ty}L{bx} {by}Z" fill="{fill}" stroke="{fill}" stroke-width="3"/>')
        self.stroke([base[0], tail, base[1]], line, 2.2)
        lines = text.count("\n") + 1
        self.text(x + w / 2, y + h / 2 + size * 0.34 - (lines - 1) * size * 0.59, text, size)

    def paper(self, x, y, w, h, text, role="plain", size=18):
        self.fits(text, size, w - 10)
        self.labelled(x, y, w, h, text, role, size)

    def save(self):
        defs = "".join(f'<path id="{name}" d="{path}"/>' for name, path in self.glyphs.values())
        defs += "".join(self.hatches.values())
        target = ROOT / f"{self.path}.svg"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.width} {self.height}" role="img" '
            f'aria-label="{self.label}"><defs>{defs}</defs>'
            f'<rect width="{self.width}" height="{self.height}" rx="16" fill="{PAPER}"/>'
            + "".join(self.parts) + "</svg>\n", encoding="utf-8")


PANEL_WIDTH, PANEL_HEIGHT, GAP = 312, 292, 16


def strip(path, label, *panels):
    """A comic strip, three panels to a row. A panel is (caption, draw); draw gets the figure and the
    panel's top left corner, and has 312 by 210 to draw in."""
    rows = (len(panels) + 2) // 3
    figure = Figure(path, 1000, rows * (PANEL_HEIGHT + GAP) + GAP, label)
    for number, (caption, draw) in enumerate(panels, 1):
        x = GAP + (number - 1) % 3 * (PANEL_WIDTH + GAP)
        y = GAP + (number - 1) // 3 * (PANEL_HEIGHT + GAP)
        figure.box(x, y, PANEL_WIDTH, PANEL_HEIGHT)
        draw(figure, x, y)
        figure.circle(x + 22, y + 22, 14)
        figure.text(x + 22, y + 28, str(number), 18)
        figure.fits(caption, 21, PANEL_WIDTH - 14)
        lines = caption.count("\n") + 1
        figure.text(x + PANEL_WIDTH / 2, y + (250 if lines == 1 else 240), caption, 21)
    figure.save()
