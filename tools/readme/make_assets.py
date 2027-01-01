"""Adapted from Brief You. Draws the README's Material 3 Expressive pictures (hero, feature cards, section headers) as SVG,
in light and dark versions. Text is turned into outlines with Google Sans Flex (the app's own
font), so GitHub shows it in that font. Icons are Material Symbols (rounded, filled).

python3 make_assets.py OUT_DIR ICONS_DIR FONT APP_ICON_PNG
"""
import base64
import math
import os
import re
import sys

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

OUT, ICONS, FONT, APP_ICON = sys.argv[1:5]
os.makedirs(OUT, exist_ok=True)

# Material 3 tonal colours (baseline purple, like the app's default scheme).
THEMES = {
    "light": dict(
        surface="#F7F2FA", surfaceHigh="#ECE6F0", on="#1D1B20", onVariant="#49454F", outline="#CAC4D0",
        primary="#6750A4", pc="#EADDFF", onPc="#21005D",
        secondary="#625B71", sc="#E8DEF8", onSc="#1D192B",
        tertiary="#7D5260", tc="#FFD8E4", onTc="#31111D",
    ),
    "dark": dict(
        surface="#1D1B20", surfaceHigh="#2B2930", on="#E6E0E9", onVariant="#CAC4D0", outline="#49454F",
        primary="#D0BCFF", pc="#4F378B", onPc="#EADDFF",
        secondary="#CCC2DC", sc="#4A4458", onSc="#E8DEF8",
        tertiary="#EFB8C8", tc="#633B48", onTc="#FFD8E4",
    ),
}

_fonts = {}


def font(wght, wdth=100):
    key = (wght, wdth)
    if key not in _fonts:
        f = TTFont(FONT)
        want = {"wght": wght, "wdth": wdth, "opsz": 18, "ROND": 100, "GRAD": 0, "slnt": 0}
        axes = {x.axisTag for x in f["fvar"].axes}
        _fonts[key] = instantiateVariableFont(f, {k: v for k, v in want.items() if k in axes})
    return _fonts[key]


def text(s, x, y, size, fill, wght=400, wdth=100, anchor="start"):
    """Text as one outlined path; returns (svg, width)."""
    f = font(wght, wdth)
    gs = f.getGlyphSet()
    cmap = f.getBestCmap()
    upm = f["head"].unitsPerEm
    scale = size / upm
    width = sum(f["hmtx"][cmap.get(ord(c), ".notdef")][0] for c in s) * scale
    x0 = x - width if anchor == "end" else x - width / 2 if anchor == "middle" else x
    pen = SVGPathPen(gs)
    cx = 0
    for c in s:
        g = cmap.get(ord(c), ".notdef")
        tp = TransformPen(pen, (scale, 0, 0, -scale, x0 + cx * scale, y))
        gs[g].draw(tp)
        cx += f["hmtx"][g][0]
    d = re.sub(r"-?\d+\.\d+", lambda m: f"{float(m.group()):.1f}".rstrip("0").rstrip("."), pen.getCommands())
    return f'<path fill="{fill}" d="{d}"/>', width


def wrap(s, size, maxw, wght=400):
    f = font(wght)
    cmap = f.getBestCmap()
    scale = size / f["head"].unitsPerEm
    w = lambda t: sum(f["hmtx"][cmap.get(ord(c), ".notdef")][0] for c in t) * scale
    lines, cur = [], ""
    for word in s.split():
        t = (cur + " " + word).strip()
        if w(t) > maxw and cur:
            lines.append(cur)
            cur = word
        else:
            cur = t
    lines.append(cur)
    return lines


def shape(kind, cx, cy, r, fill, rot=0):
    """Material shapes: wavy-edged circles (cookie, flower, clover, sunny), a pill or a soft square."""
    if kind == "pill":
        return f'<rect x="{cx-r}" y="{cy-r*0.72}" width="{2*r}" height="{1.44*r}" rx="{0.72*r}" fill="{fill}"/>'
    if kind == "square":
        return f'<rect x="{cx-r*0.9}" y="{cy-r*0.9}" width="{1.8*r}" height="{1.8*r}" rx="{0.55*r}" fill="{fill}"/>'
    n, a, sharp = {
        "cookie9": (9, 0.07, 1), "cookie7": (7, 0.09, 1), "cookie4": (4, 0.12, 1),
        "clover4": (4, 0.22, 1), "flower8": (8, 0.12, 1), "sunny": (8, 0.07, 2.2), "burst": (12, 0.06, 1),
    }[kind]
    pts = []
    for i in range(361):
        t = math.radians(i) + math.radians(rot)
        wave = math.cos(n * t)
        if sharp != 1:
            wave = math.copysign(abs(wave) ** (1 / sharp), wave)
        rr = r * (1 - a + a * wave)
        pts.append(f"{cx + rr*math.cos(t):.1f},{cy + rr*math.sin(t):.1f}")
    return f'<path fill="{fill}" d="M{" L".join(pts)}Z"/>'


SPARKLE = "M12 2l2.2 7.8L22 12l-7.8 2.2L12 22l-2.2-7.8L2 12l7.8-2.2z"


def icon(name, cx, cy, size, fill):
    if name == "sparkle":
        s = size / 24
        return f'<path transform="translate({cx-size/2:.1f},{cy-size/2:.1f}) scale({s:.3f})" d="{SPARKLE}" fill="{fill}"/>'
    svg = open(os.path.join(ICONS, f"{name}-fill.svg")).read()
    d = " ".join(re.findall(r' d="([^"]+)"', svg))
    s = size / 960
    return f'<path transform="translate({cx-size/2:.1f},{cy+size/2:.1f}) scale({s:.4f})" d="{d}" fill="{fill}"/>'


def wave(x0, x1, y, amp, length, stroke, color):
    pts = []
    x = x0
    while x <= x1:
        pts.append(f"{x:.1f},{y + amp*math.sin((x-x0)/length*2*math.pi):.1f}")
        x += 2
    return f'<polyline points="{" ".join(pts)}" fill="none" stroke="{color}" stroke-width="{stroke}" stroke-linecap="round" stroke-linejoin="round"/>'


def svg(w, h, body, label):
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="{w}" height="{h}" '
        f'viewBox="0 0 {w} {h}" role="img" aria-label="{label}"><title>{label}</title>{body}</svg>'
    )


def write(name, content):
    open(os.path.join(OUT, name), "w").write(content)


app_icon = "data:image/png;base64," + base64.b64encode(open(APP_ICON, "rb").read()).decode()

# Hero ------------------------------------------------------------------------------------------
NAME, TAG = "Muslim You", "Muslim You: prayer times, Quran, Hadith and Dua, offline on your phone"
for mode, c in THEMES.items():
    W, H = 880, 280
    b = f'<rect width="{W}" height="{H}" rx="40" fill="{c["surface"]}"/>'
    b += f'<clipPath id="h"><rect width="{W}" height="{H}" rx="40"/></clipPath><g clip-path="url(#h)">'
    b += shape("cookie9", 815, 60, 125, c["pc"], 10)
    b += shape("flower8", 735, 268, 72, c["tc"], 5)
    b += shape("clover4", 860, 238, 58, c["sc"], 20)
    b += wave(690, 880, 168, 8, 40, 6, c["primary"])
    b += "</g>"
    b += f'<image x="56" y="56" width="120" height="120" xlink:href="{app_icon}" href="{app_icon}"/>'
    b += text(NAME, 200, 128, 60, c["on"], 650, 122)[0]
    for i, line in enumerate(["Prayer times, Quran, Hadith and Dua,", "worked out and stored on your phone."]):
        b += text(line, 202, 172 + i * 28, 21, c["onVariant"], 450)[0]
    write(f"hero-{mode}.svg", svg(W, H, b, TAG))

# Feature cards ---------------------------------------------------------------------------------
CARDS = [
    ("times", "Prayer times", "Countdown, reminders and azaan, with no internet", "schedule", "cookie9", "p"),
    ("sky", "Living sky", "The scene and the colours change through the day", "palette", "sunny", "t"),
    ("quran", "Quran", "16-line mushaf or verse by verse, with tafseer", "menu_book", "clover4", "s"),
    ("hadith", "Hadith", "Collections to read, search and save", "auto_stories", "flower8", "t"),
    ("dua", "Dua", "Hisnul Muslim categories and a tap counter", "volunteer_activism", "burst", "p"),
    ("qibla", "Qibla", "A compass that turns green when you face it", "explore", "cookie4", "s"),
]
for key, title, sub, ic, sh, tone in CARDS:
    for mode, c in THEMES.items():
        W, H = 288, 176
        bg = {"p": c["pc"], "s": c["sc"], "t": c["tc"]}[tone]
        fg = {"p": c["onPc"], "s": c["onSc"], "t": c["onTc"]}[tone]
        accent = {"p": c["primary"], "s": c["secondary"], "t": c["tertiary"]}[tone]
        b = f'<rect width="{W}" height="{H}" rx="32" fill="{bg}"/>'
        b += shape(sh, 52, 52, 30, accent, 12) + icon(ic, 52, 52, 26, bg)
        b += text(title, 24, 116, 21, fg, 650, 110)[0]
        lines = wrap(sub, 14.5, W - 48)
        assert len(lines) <= 2, lines
        for i, line in enumerate(lines):
            t = text(line, 24, 142 + i * 20, 14.5, fg, 420)[0]
            b += t.replace(f'fill="{fg}"', f'fill="{fg}" fill-opacity="0.8"')
        write(f"card-{key}-{mode}.svg", svg(W, H, b, f"{title}: {sub}"))

# Section headers and tables --------------------------------------------------------------------
SECTIONS = [
    ("install", "Install", "download", "cookie9", "p", [
        ("Download", "Get the APK from the latest release, on Android 8.0 or newer."),
        ("Updates", "Add the repository to Obtainium, or install the new APK over the old one."),
        ("Nightly", "Test builds install next to the release, as a separate app."),
    ]),
    ("namaz", "Namaz", "mosque", "sunny", "t", [
        ("Times", "Worked out on the phone; choose the city, method and Asr rule."),
        ("Reminders", "Notifications and an azaan, a few minutes early if you like."),
        ("Calendar", "Hijri date and month view."),
        ("Daily", "A verse and a hadith for each day of the year, with explanations and lessons."),
    ]),
    ("reading", "Reading", "menu_book", "square", "s", [
        ("Quran", "IndoPak script, Urdu and English, Ibn Kathir tafseer, bookmarks."),
        ("Hadith", "Bukhari, Muslim, the Sunan and more, with search."),
        ("Dua", "Arabic, transliteration and English, with saved duas."),
        ("Names", "The names of Allah and of the Prophet."),
    ]),
    ("look", "Look and feel", "palette", "burst", "p", [
        ("Colour", "Material 3 schemes made from the colour of the sky."),
        ("Motion", "Material 3 Expressive movement and haptics."),
        ("Backup", "Settings, bookmarks and saved items in one file."),
    ]),
]
for key, title, ic, sh, tone, rows in SECTIONS:
    for mode, c in THEMES.items():
        accent = {"p": c["primary"], "s": c["secondary"], "t": c["tertiary"]}[tone]
        cont = {"p": c["pc"], "s": c["sc"], "t": c["tc"]}[tone]
        W, H = 880, 72
        b = shape(sh, 30, 36, 28, cont, 10) + icon(ic, 30, 36, 26, accent)
        t, w = text(title, 74, 46, 28, c["on"], 650, 112)
        b += t + wave(74 + w + 24, W - 8, 37, 4, 22, 3.5, c["outline"])
        write(f"h-{key}-{mode}.svg", svg(W, H, b, title))
        RH, GAP, b = 52, 3, ""
        for i, (name, desc) in enumerate(rows):
            y = i * (RH + GAP)
            top = 22 if i == 0 else 6
            bot = 22 if i == len(rows) - 1 else 6
            b += (f'<path fill="{c["surfaceHigh"]}" d="M{top},{y} H{W-top} Q{W},{y} {W},{y+top} V{y+RH-bot} '
                  f'Q{W},{y+RH} {W-bot},{y+RH} H{bot} Q0,{y+RH} 0,{y+RH-bot} V{y+top} Q0,{y} {top},{y} Z"/>')
            b += text(name, 22, y + 32, 16, c["on"], 620)[0]
            t, w = text(desc, 180, y + 31, 16, c["onVariant"], 420)
            assert 180 + w < W - 16, (desc, w)
            b += t
        write(f"t-{key}-{mode}.svg", svg(W, len(rows) * RH + (len(rows) - 1) * GAP, b, " ".join(f"{a}: {d}" for a, d in rows)))
print("ok")
