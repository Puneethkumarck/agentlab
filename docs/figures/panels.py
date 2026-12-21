"""Numbered story panels: small drawings with a caption, laid out as a comic strip."""

from sketch import ICONS, INK, MUTED, ROLES, Figure

ICONS.update({
    "person": "M40 15A10 10 0 1 1 20 15A10 10 0 1 1 40 15ZM13 57V43Q13 29 26 29H34Q47 29 47 43V57Z",
    "folder": "M5 13H23L29 20H55V50H5ZM5 27H55",
    "tag": "M6 10H30L54 34L34 54L6 28ZM22 21A4 4 0 1 1 14 21A4 4 0 1 1 22 21Z",
    "lock": "M12 27H48V55H12ZM19 27V19Q19 6 30 6Q41 6 41 19V27M30 38V46",
    "clock": "M53 30A23 23 0 1 1 7 30A23 23 0 1 1 53 30ZM30 17V31L40 36",
    "thumb": "M6 28H17V54H6ZM17 30L28 7Q36 7 35 16L33 24H50Q55 26 53 32L48 50Q47 54 42 54H17Z",
    "thumbdown": "M6 32H17V6H6ZM17 30L28 53Q36 53 35 44L33 36H50Q55 34 53 28L48 10Q47 6 42 6H17Z",
    "link": "M25 35L35 25M27 19L34 12Q41 6 48 12Q54 19 48 26L41 33M33 41L26 48Q19 54 12 48Q6 41 12 34L19 27",
    "table": "M6 10H54V50H6ZM6 23H54M6 36H54M25 10V50",
    "runs": "M54 30A24 24 0 1 1 6 30A24 24 0 1 1 54 30ZM24 19L42 30L24 41Z",
    "flag": "M13 56V6M13 9H48L39 20L48 31H13",
    "stop": "M20 6H40L54 20V40L40 54H20L6 40V20ZM18 30H42",
})

WIDTH, GAP, ART, LINE, CAPTION = 312, 16, 140, 20, 17


def lines(f, x, y, text, size, width, anchor="middle"):
    """Text centred on y, made smaller until its widest line fits."""
    rows = text.split("\n")
    while max(f.measure(row, size) for row in rows) > width and size > 13:
        size -= 0.5
    f.fits(text, size, width + 1)
    f.text(x, y + size * 0.34 - (len(rows) - 1) * size * 0.59, text, size, anchor)


def who(f, x, y, spec):
    """An icon with its name below, centred on x."""
    name, role, label = spec.split(":", 2)
    f.icon(name, x - 33, y + 18, 1.1, role)
    lines(f, x, y + 104, label, 18, 106)


def arrow(left, text, right):
    def draw(f, x, y):
        who(f, x + 58, y, left)
        who(f, x + 254, y, right)
        f.arrow((x + 106, y + 60), (x + 206, y + 60))
        lines(f, x + 156, y + (28 if "\n" in text else 38), text, 18, 122)

    return draw


def note(left, text, role):
    def draw(f, x, y):
        who(f, x + 56, y, left)
        f.circle(x + 104, y + 74, 4, role)
        f.circle(x + 97, y + 86, 2.6, role)
        f.box(x + 114, y + 16, 184, 100, role)
        lines(f, x + 206, y + 66, text, 20, 170)

    return draw


def rows(left, *items):
    def draw(f, x, y):
        who(f, x + 56, y, left)
        step = 112 / len(items)
        for number, item in enumerate(items):
            name, role, text = item.split(":", 2)
            middle = y + 12 + step * (number + 0.5)
            f.icon(name, x + 116, middle - 13, 0.43, role)
            lines(f, x + 150, middle, text, 18, 152, "start")

    return draw


def turn(before, before_role, after, after_role, text):
    def draw(f, x, y):
        for left, words, role in ((14, before, before_role), (178, after, after_role)):
            f.box(x + left, y + 30, 120, 88, role)
            lines(f, x + left + 60, y + 74, words, 18, 110)
        f.arrow((x + 138, y + 74), (x + 174, y + 74))
        if text:
            lines(f, x + 156, y + 20, text, 17, 90)

    return draw


def wrap(f, text, size, width):
    found = [""]
    for word in text.split():
        longer = f"{found[-1]} {word}".strip()
        if f.measure(longer, size) > width:
            found.append(word)
        else:
            found[-1] = longer
    return found


def story(path, panels):
    """Three panels to a row. A panel is (drawing, caption, "role:mark" or "", optional heading)."""
    probe = Figure(path, 0, 0, "")
    captions = [wrap(probe, panel[1], CAPTION, WIDTH - 28) for panel in panels]
    starts = range(0, len(panels), 3)
    marked = [any(panel[2] for panel in panels[start:start + 3]) for start in starts]
    titled = len(panels[0]) > 3
    top = 30 if titled else 14
    heights = [top + ART + max(map(len, captions[start:start + 3])) * LINE + (44 if mark else 16)
               for start, mark in zip(starts, marked)]
    label = " ".join(f"{number}. {panel[1]}" for number, panel in enumerate(panels, 1)).replace('"', "'")
    figure = Figure(path, 1000, sum(heights) + GAP * (len(heights) + 1), label)
    y = GAP
    for start, height in zip(starts, heights):
        for column, panel in enumerate(panels[start:start + 3]):
            x = GAP + column * (WIDTH + GAP)
            draw, _, mark = panel[:3]
            figure.box(x, y, WIDTH, height)
            draw(figure, x, y + top)
            if titled:
                figure.text(x + 16, y + 30, panel[3], 25, "start", ROLES["agent"][1])
            else:
                figure.circle(x + 20, y + 20, 13)
                figure.text(x + 20, y + 26, str(start + column + 1), 17)
            words = captions[start + column]
            below = y + top + ART + 14
            figure.text(x + 16, below, "\n".join(words), CAPTION, "start")
            if mark:
                role, text = mark.split(":")
                figure.labelled(x + 16, below + len(words) * LINE - 6, figure.measure(text, 16) + 24, 26, text, role, 16)
        y += height + GAP
    figure.save()


def picture_map(path):
    f = Figure(path, 1000, 715, "A map of the agent: your channel, the decision to speak, the look-up, the reply, "
                                "how it is checked, and the outside world")
    f.stroke([(14, 228), (622, 228), (622, 548), (240, 548)], MUTED, 2.4, "2 9")

    def area(x, y, w, h, role, title, *rows_of_items):
        f.box(x, y, w, h, role, radius=22)
        f.text(x + 22, y + 34, title, 25, "start")
        for number, items in enumerate(rows_of_items):
            step = w / len(items)
            for place, item in enumerate(items):
                name, icon_role, label = item.split(":")
                middle = x + step * (place + 0.5)
                f.icon(name, middle - 29, y + 50 + number * 115, 0.97, icon_role)
                f.text(middle, y + 130 + number * 115, label, 20)

    area(20, 20, 330, 185, "you", "Your channel", ("bubble:plain:Question", "eyes:agent:Offer", "thumb:plain:Thumbs"))
    f.icon("people", 440, 34, 1.7, "you")
    f.text(490, 164, "You: anyone in the channel", 20)
    f.arrow((424, 96), (360, 104))
    f.arrow((556, 96), (620, 104))
    area(640, 20, 340, 185, "outside", "Speak up, or not?",
         ("database:agent:Notebook", "brain:plain:Screening", "jar:safety:Daily cap"))
    area(20, 250, 580, 278, "agent", "Look it up",
         ("folder:outside:Code", "tag:outside:Issues", "runs:outside:CI runs", "chats:outside:Thread"),
         ("gauge:safety:Limits", "shield:safety:Safety", "doc:data:Draft", "pencil:plain:Checks"))
    area(640, 250, 340, 278, "safety", "The reply", ("bubble:agent:Plain words", "table:agent:Table"),
         ("image:agent:Diagram", "cloud:fail:Failures"))
    area(20, 566, 250, 134, "outside", "Outside world")
    for place, item in enumerate(("chats:Slack", "folder:GitHub", "brain:Claude", "brain:Jev")):
        name, label = item.split(":")
        f.icon(name, 34 + 58 * place, 614, 0.75, "plain")
        f.text(56 + 58 * place, 682, label, 17)
    area(290, 566, 690, 134, "plain", "Can we trust it?")
    f.text(312, 632, "free tests, a paid exam,\nand people who look", 18, "start", INK)
    for place, item in enumerate(("doc:plain:Tests", "table:agent:Evals", "chart:agent:Dashboard", "link:outside:Traces")):
        name, role, label = item.split(":")
        f.icon(name, 531 + 118 * place, 598, 0.97, role)
        f.text(560 + 118 * place, 682, label, 20)
    f.save()
