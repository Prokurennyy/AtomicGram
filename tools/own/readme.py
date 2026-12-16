#!/usr/bin/env python3
"""Draws the README pictures into docs/readme, a dark and a light set.

  npm i @fontsource/unbounded @fontsource/onest
  pip install fonttools brotli uharfbuzz
  python3 tools/own/readme.py path/to/node_modules

GitHub shows SVG without outside fonts, so all text is turned into outlines.
Both fonts are under the SIL Open Font License.
"""
import io, math, pathlib, sys
import uharfbuzz as hb
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "docs/readme"
FONTS = pathlib.Path(sys.argv[1]) / "@fontsource"
W = 800

THEMES = {
    "dark": dict(bg="#000000", fg="#ffffff", mid="#a3a3a3", dim="#6e6e6e", line="#333333"),
    "light": dict(bg="#ffffff", fg="#000000", mid="#525252", dim="#7a7a7a", line="#d0d0d0"),
}


class Font:
    def __init__(self, family, weight):
        self.parts = []
        for subset in ("cyrillic", "latin"):
            path = FONTS / family / "files" / f"{family}-{subset}-{weight}-normal.woff2"
            font = TTFont(path)
            font.flavor = None
            data = io.BytesIO()
            font.save(data)
            self.parts.append((font, font.getGlyphSet(), font.getBestCmap(),
                               hb.Font(hb.Face(data.getvalue()))))
        self.em = self.parts[0][0]["head"].unitsPerEm

    def runs(self, text):
        runs = []
        for char in text:
            index = next((i for i in ((1, 0) if char == " " or ord(char) < 0x400 else (0, 1))
                          if ord(char) in self.parts[i][2]), None)
            if index is None:
                sys.exit(f"No glyph for {char!r}")
            if runs and runs[-1][0] == index:
                runs[-1][1] += char
            else:
                runs.append([index, char])
        return runs

    def layout(self, text, size, x=0., y=0.):
        """Returns path data, end x and the x range of every character."""
        scale, paths, spans = size / self.em, [], []
        for index, run in self.runs(text):
            _, glyphs, _, shaper = self.parts[index]
            buffer = hb.Buffer()
            buffer.add_str(run)
            buffer.guess_segment_properties()
            hb.shape(shaper, buffer)
            for info, pos in zip(buffer.glyph_infos, buffer.glyph_positions):
                pen = SVGPathPen(glyphs, lambda v: f"{v:.1f}".rstrip("0").rstrip("."))
                glyphs[shaper.glyph_to_string(info.codepoint)].draw(TransformPen(
                    pen, (scale, 0, 0, -scale, x + pos.x_offset * scale, y)))
                paths.append(pen.getCommands())
                spans.append((x, x + pos.x_advance * scale))
                x += pos.x_advance * scale
        return paths, x, spans


TITLE, HEAD, BODY, BOLD = (Font("unbounded", 700), Font("unbounded", 500),
                           Font("onest", 400), Font("onest", 600))


class Card:
    def __init__(self, width, height, theme, frame=True):
        self.c, self.width, self.height, self.body = theme, width, height, []
        if frame:
            self.body.append(
                f'<rect x="1" y="1" width="{width - 2}" height="{height - 2}" rx="28" '
                f'fill="{theme["bg"]}" stroke="{theme["line"]}" stroke-width="2"/>')

    def add(self, markup):
        self.body.append(markup)

    def text(self, font, text, size, x, y, color="fg", anchor="start"):
        width = font.layout(text, size)[1]
        x -= {"start": 0, "middle": width / 2, "end": width}[anchor]
        if x < 20 or x + width > self.width - 16:
            sys.exit(f"Does not fit: {text}")
        paths, end, _ = font.layout(text, size, x, y)
        self.add(f'<path fill="{self.c[color]}" d="{"".join(paths)}"/>')
        return x, end

    def save(self, name, theme, style=""):
        OUT.mkdir(parents=True, exist_ok=True)
        (OUT / f"{name}-{theme}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.width} {self.height}">'
            f'{style}{"".join(self.body)}</svg>\n')


def hero(c, theme):
    card = Card(W, 420, c)
    size, base = 88, 204
    _, width, _ = TITLE.layout("AtomicGram", size)
    left = (W - width) / 2
    paths, _, spans = TITLE.layout("AtomicGram", size, left, base)
    # The "o" of the name is the nucleus, the orbits repeat the Atom logo.
    cx, cy, r = sum(spans[2]) / 2, base - size * .285, size * .295
    for i, (angle, time) in enumerate(((35, 9), (-35, 12))):
        rx, ry = 150, 46
        orbit = f"M{-rx} 0A{rx} {ry} 0 1 1 {rx} 0A{rx} {ry} 0 1 1 {-rx} 0"
        rest = math.radians((200, 310)[i])
        card.add(
            f'<g transform="translate({cx:.1f} {cy:.1f}) rotate({angle})">'
            f'<path d="{orbit}" fill="none" stroke="{c["dim"]}" stroke-width="1.5"/>'
            f'<circle class="move" r="6" fill="{c["fg"]}"><animateMotion dur="{time}s" '
            f'begin="-{i * 3}s" repeatCount="indefinite" path="{orbit}"/></circle>'
            f'<circle class="rest" r="6" cx="{rx * math.cos(rest):.1f}" '
            f'cy="{ry * math.sin(rest):.1f}" fill="{c["fg"]}"/></g>')
    letters = "".join(p for i, p in enumerate(paths) if i != 2)
    # An outline in the background colour keeps the letters clear of the orbits.
    card.add(f'<path d="{letters}" fill="{c["fg"]}" stroke="{c["bg"]}" '
             f'stroke-width="20" stroke-linejoin="round" paint-order="stroke"/>')
    card.add(f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r:.1f}" fill="{c["fg"]}" '
             f'stroke="{c["bg"]}" stroke-width="5" paint-order="stroke"/>')
    card.text(BODY, "Неофициальный клиент Telegram для Windows.", 29, W / 2, 334, "fg", "middle")
    card.text(BODY, "Чёрный, белый и ничего лишнего.", 29, W / 2, 376, "mid", "middle")
    card.save("hero", theme,
              "<style>.rest{display:none}@media(prefers-reduced-motion:reduce)"
              "{.move{display:none}.rest{display:inline}}</style>")


ELEMENTS = (
    ("Pl", "Плагины", "Формат exteraGram"),
    ("Px", "Прокси", "Встроен, WebSocket"),
    ("St", "Стример", "Прячет имена и чаты"),
    ("Ai", "ИИ-чат", "Со своим ключом"),
    ("Ln", "Лента", "Все каналы подряд"),
    ("Pr", "Перевод", "Сообщения и чаты"),
)


def elements(c, theme):
    gap, cell_w, cell_h, top = 14, 393, 218, 88
    card = Card(W, top + 3 * cell_h + 2 * gap, c, frame=False)
    card.text(HEAD, "Из чего состоит", 38, 22, 48)
    for i, (symbol, name, about) in enumerate(ELEMENTS):
        x, y = (i % 2) * (cell_w + gap), top + (i // 2) * (cell_h + gap)
        card.add(f'<rect x="{x + 1}" y="{y + 1}" width="{cell_w - 2}" height="{cell_h - 2}" '
                 f'rx="20" fill="{c["bg"]}" stroke="{c["line"]}" stroke-width="2"/>')
        card.text(TITLE, symbol, 72, x + 26, y + 92)
        card.text(BOLD, name, 33, x + 28, y + 149)
        card.text(BODY, about, 27, x + 28, y + 187, "mid")
    card.save("elements", theme)


REMOVED = ("Ghost mode", "Коты", "Звуки интерфейса", "Чужие серверы", "Чужой ключ API")


def removed(c, theme):
    card = Card(W, 520, c)
    card.text(HEAD, "Чего здесь нет", 38, 40, 74)
    for i, name in enumerate(REMOVED):
        y = 158 + i * 70
        start, end = card.text(HEAD, name, 46, 40, y, "mid")
        card.add(f'<path d="M{start - 8:.1f} {y - 16}H{end + 8:.1f}" '
                 f'stroke="{c["fg"]}" stroke-width="3.5"/>')
    card.text(BODY, "Закрыто в core, настройками не вернуть.", 27, 40, 492, "mid")
    card.save("removed", theme)


# 2 is done, 1 is in progress, 0 is ahead.
STEPS = (
    (2, "Свой core и название"),
    (1, "Первая сборка под Windows"),
    (0, "Чёрно-белая тема"),
    (0, "Своя иконка"),
    (0, "Версия 1.0"),
)


def steps(c, theme):
    card = Card(W, 120 + len(STEPS) * 66, c)
    card.text(HEAD, "Путь к версии 1.0", 38, 40, 74)
    ys = [142 + i * 66 for i in range(len(STEPS))]
    card.add(f'<path d="M56 {ys[0]}V{ys[-1]}" stroke="{c["line"]}" stroke-width="3"/>')
    for y, (state, name) in zip(ys, STEPS):
        card.add(f'<circle cx="56" cy="{y}" r="13" fill="{c["fg"] if state == 2 else c["bg"]}" '
                 f'stroke="{c["fg"] if state else c["dim"]}" stroke-width="3"/>')
        if state == 1:
            card.add(f'<circle cx="56" cy="{y}" r="5.5" fill="{c["fg"]}"/>')
        card.text(BOLD if state else BODY, name, 31, 92, y + 11, "fg" if state else "mid")
    card.save("steps", theme)


def button(name, label, c, theme):
    card = Card(256, 84, c)
    card.text(BOLD, label, 30, 128, 53, "fg", "middle")
    card.save(f"btn-{name}", theme)


for theme, colors in THEMES.items():
    for draw in (hero, elements, removed, steps):
        draw(colors, theme)
    for name, label in (("build", "Сборка"), ("core", "Core"), ("actions", "Запуски")):
        button(name, label, colors, theme)
