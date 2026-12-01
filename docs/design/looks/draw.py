"""Draw the three candidate looks of X-06 and check them.

For each look this writes, next to this file:
  <look>.svg        the sample board, light and dark, with the colour swatches
  <look>-check.svg  the same boards as seen, in greyscale and with the three
                    common types of colour blindness
and prints the contrast and side-separation tables used on ../looks.md.

Run from the repository root:  python3 docs/design/looks/draw.py
Needs only Python 3. Every colour on the board is solid, so a simulated view is
the same drawing with each colour passed through the simulation.
"""

import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))

# ---------------------------------------------------------------------------
# The looks. "you" is the player's side, "them" the computer's (the gnome and
# every boss). Pale inks hatch a closed triangle and shade the pictures.
# ---------------------------------------------------------------------------

LOOKS = [
    {
        "id": "moss-ember",
        "name": "Moss and Ember",
        "paper_name": "warm kraft",
        "you_name": "Ember", "them_name": "Moss",
        "frame": "kraft",
        "light": {
            "paper": "#EDE1C8", "board": "#F5ECDA", "card": "#FBF6EA",
            "you": "#9E470A", "them": "#182C13",
            "you_pale": "#E3B693", "them_pale": "#B9C49F",
            "pencil": "#2B2620", "graphite": "#5C5246",
        },
        "dark": {
            "paper": "#1D1914", "board": "#241F18", "card": "#29241D",
            "you": "#FFC680", "them": "#6A9A4C",
            "you_pale": "#4C301E", "them_pale": "#2B3B1F",
            "pencil": "#EFE6D6", "graphite": "#ADA190",
        },
    },
    {
        "id": "pine-amber",
        "name": "Pine and Amber",
        "paper_name": "birch",
        "you_name": "Amber", "them_name": "Pine",
        "frame": "hoop",
        "light": {
            "paper": "#EEF0EA", "board": "#F7F8F4", "card": "#FFFFFF",
            "you": "#A15800", "them": "#0E3431",
            "you_pale": "#E8C899", "them_pale": "#B2CEC8",
            "pencil": "#232826", "graphite": "#535C58",
        },
        "dark": {
            "paper": "#151A19", "board": "#1B2120", "card": "#1F2625",
            "you": "#FFC874", "them": "#4D9C92",
            "you_pale": "#523C1E", "them_pale": "#1E4641",
            "pencil": "#E7ECEA", "graphite": "#9DA8A4",
        },
    },
    {
        "id": "bramble-fern",
        "name": "Bramble and Fern",
        "paper_name": "oat linen",
        "you_name": "Fern", "them_name": "Bramble",
        "frame": "stitch",
        "light": {
            "paper": "#EAE5DB", "board": "#F4F0E9", "card": "#FBF9F5",
            "you": "#36741F", "them": "#3A1A4E",
            "you_pale": "#B3CEA0", "them_pale": "#D2BFDE",
            "pencil": "#29252A", "graphite": "#5A5459",
        },
        "dark": {
            "paper": "#1B181D", "board": "#211D24", "card": "#252128",
            "you": "#ADE38E", "them": "#AE86CA",
            "you_pale": "#2E4125", "them_pale": "#463358",
            "pencil": "#ECE6EE", "graphite": "#A69DA9",
        },
    },
]

# ---------------------------------------------------------------------------
# Colour maths
# ---------------------------------------------------------------------------


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))


def rgb_hex(c):
    return "#" + "".join(f"{round(max(0, min(1, v)) * 255):02X}" for v in c)


def to_lin(v):
    return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4


def to_srgb(v):
    v = max(0.0, min(1.0, v))
    return v * 12.92 if v <= 0.0031308 else 1.055 * v ** (1 / 2.4) - 0.055


def luminance(h):
    r, g, b = (to_lin(v) for v in hex_rgb(h))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(a, b):
    la, lb = sorted((luminance(a), luminance(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def cut2(x):
    """Cut (not round) to two decimals, as the WebAIM checker shows."""
    return math.floor(x * 100) / 100


# Machado, Oliveira and Fernandes (2009), severity 1.0, in linear RGB.
MACHADO = {
    "protanopia": ((0.152286, 1.052583, -0.204868),
                   (0.114503, 0.786281, 0.099216),
                   (-0.003882, -0.048116, 1.051998)),
    "deuteranopia": ((0.367322, 0.860646, -0.227968),
                     (0.280085, 0.672501, 0.047413),
                     (-0.011820, 0.042940, 0.968881)),
    "tritanopia": ((1.255528, -0.076749, -0.178779),
                   (-0.078411, 0.930809, 0.147602),
                   (0.004733, 0.691367, 0.303900)),
}

VIEWS = ["seen", "greyscale", "protanopia", "deuteranopia", "tritanopia"]
SEPARATION_RATIO = 1.8   # lightness ratio between the two side inks, every view
SEPARATION_DE = 15       # CIEDE2000 difference between them, every view


def simulate(h, view):
    if view == "seen":
        return h.upper()
    if view == "greyscale":
        g = to_srgb(luminance(h))
        return rgb_hex((g, g, g))
    lin = [to_lin(v) for v in hex_rgb(h)]
    m = MACHADO[view]
    out = [sum(m[i][j] * lin[j] for j in range(3)) for i in range(3)]
    return rgb_hex([to_srgb(v) for v in out])


def lab(h):
    r, g, b = (to_lin(v) for v in hex_rgb(h))
    x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047
    y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b)
    z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883

    def f(t):
        return t ** (1 / 3) if t > 216 / 24389 else (24389 / 27 * t + 16) / 116
    fx, fy, fz = f(x), f(y), f(z)
    return 116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)


def delta_e2000(h1, h2):
    L1, a1, b1 = lab(h1)
    L2, a2, b2 = lab(h2)
    C1, C2 = math.hypot(a1, b1), math.hypot(a2, b2)
    Cb = (C1 + C2) / 2
    G = 0.5 * (1 - math.sqrt(Cb ** 7 / (Cb ** 7 + 25 ** 7)))
    a1p, a2p = (1 + G) * a1, (1 + G) * a2
    C1p, C2p = math.hypot(a1p, b1), math.hypot(a2p, b2)
    h1p = math.degrees(math.atan2(b1, a1p)) % 360
    h2p = math.degrees(math.atan2(b2, a2p)) % 360
    dLp, dCp = L2 - L1, C2p - C1p
    if C1p * C2p == 0:
        dhp = 0
    elif abs(h2p - h1p) <= 180:
        dhp = h2p - h1p
    elif h2p - h1p > 180:
        dhp = h2p - h1p - 360
    else:
        dhp = h2p - h1p + 360
    dHp = 2 * math.sqrt(C1p * C2p) * math.sin(math.radians(dhp / 2))
    Lbp, Cbp = (L1 + L2) / 2, (C1p + C2p) / 2
    if C1p * C2p == 0:
        hbp = h1p + h2p
    elif abs(h1p - h2p) <= 180:
        hbp = (h1p + h2p) / 2
    elif h1p + h2p < 360:
        hbp = (h1p + h2p + 360) / 2
    else:
        hbp = (h1p + h2p - 360) / 2
    T = (1 - 0.17 * math.cos(math.radians(hbp - 30)) + 0.24 * math.cos(math.radians(2 * hbp))
         + 0.32 * math.cos(math.radians(3 * hbp + 6)) - 0.20 * math.cos(math.radians(4 * hbp - 63)))
    dtheta = 30 * math.exp(-(((hbp - 275) / 25) ** 2))
    Rc = 2 * math.sqrt(Cbp ** 7 / (Cbp ** 7 + 25 ** 7))
    Sl = 1 + 0.015 * (Lbp - 50) ** 2 / math.sqrt(20 + (Lbp - 50) ** 2)
    Sc = 1 + 0.045 * Cbp
    Sh = 1 + 0.015 * Cbp * T
    Rt = -math.sin(math.radians(2 * dtheta)) * Rc
    return math.sqrt((dLp / Sl) ** 2 + (dCp / Sc) ** 2 + (dHp / Sh) ** 2
                     + Rt * (dCp / Sc) * (dHp / Sh))


# ---------------------------------------------------------------------------
# Drawing. Sizes are in dp, drawn at 1 px per dp.
# ---------------------------------------------------------------------------

W, H = 360, 470          # one phone-width panel
CX, CY, R = 180, 240, 118  # board centre and the polygon's radius
BOARD_R = 150            # the round board

# One position on 6 points. The computer moved first and has just closed
# triangle 1-2-4 with its fourth line. The player owns three lines; the free
# line 0-5 would close the player's triangle 0-3-5, so it shows as danger.
YOU_LINES = [(0, 3), (3, 5), (2, 3)]
THEM_LINES = [(0, 1), (1, 2), (2, 4), (1, 4)]
DANGER = (0, 5)
CLOSED = (1, 2, 4)


def pt(i, n=6):
    a = math.radians(-90 + 360 * i / n)
    return CX + R * math.cos(a), CY + R * math.sin(a)


def thread(a, b):
    """A line spun like thread: a quadratic curve with a slight downward sag."""
    (x1, y1), (x2, y2) = pt(a), pt(b)
    length = math.hypot(x2 - x1, y2 - y1)
    sag = 0.035 * length
    mx, my = (x1 + x2) / 2, (y1 + y2) / 2 + sag
    return f"M{x1:.1f},{y1:.1f} Q{mx:.1f},{my:.1f} {x2:.1f},{y2:.1f}"


def tri_path(t):
    p = [pt(i) for i in t]
    return "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in p) + " Z"


def scribble(t, c):
    """Zigzag strokes across the closed triangle, like a crossed-out sum."""
    p = [pt(i) for i in t]
    xs, ys = [q[0] for q in p], [q[1] for q in p]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    pts, k, y = [], 0, y0 + 10
    while y < y1 - 4:
        pts.append((x0 + 6 if k % 2 == 0 else x1 - 6, y))
        y += 11
        k += 1
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts)
    return (f'<path d="{d}" fill="none" stroke="{c}" stroke-width="1.6" '
            f'stroke-linejoin="round" stroke-linecap="round" clip-path="url(#tri{{id}})"/>')


def crack(t, c):
    """A jagged crack across the triangle's middle."""
    p = [pt(i) for i in t]
    (ax, ay), (bx, by) = p[0], ((p[1][0] + p[2][0]) / 2, (p[1][1] + p[2][1]) / 2)
    pts = []
    for k in range(7):
        s = k / 6
        x, y = ax + (bx - ax) * s, ay + (by - ay) * s
        off = (-5 if k % 2 else 5) if 0 < k < 6 else 0
        pts.append((x + off, y))
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts)
    return f'<path d="{d}" fill="none" stroke="{c}" stroke-width="2.2" stroke-linejoin="miter"/>'


def portrait(x, y, ink, pale, card, pencil, face=True):
    """A stand-in for the opponent's picture: a gnome-hat doodle in a round frame."""
    s = [f'<circle cx="{x}" cy="{y}" r="30" fill="{card}" stroke="{pencil}" stroke-width="1.5"/>']
    if face:
        s.append(f'<ellipse cx="{x}" cy="{y + 22}" rx="16" ry="3" fill="{pale}"/>')
        s.append(f'<path d="M{x - 15},{y + 4} Q{x},{y - 34} {x + 6},{y - 30} Q{x + 22},{y - 24} '
                 f'{x + 18},{y - 14} Q{x + 10},{y - 22} {x + 15},{y + 4} Z" fill="{ink}"/>')
        s.append(f'<circle cx="{x - 6}" cy="{y + 9}" r="4" fill="#FFFFFF" stroke="{ink}" stroke-width="1.2"/>')
        s.append(f'<circle cx="{x + 6}" cy="{y + 9}" r="4" fill="#FFFFFF" stroke="{ink}" stroke-width="1.2"/>')
        s.append(f'<circle cx="{x - 5}" cy="{y + 10}" r="1.6" fill="{pencil}"/>')
        s.append(f'<circle cx="{x + 7}" cy="{y + 10}" r="1.6" fill="{pencil}"/>')
        s.append(f'<path d="M{x - 12},{y + 15} Q{x},{y + 27} {x + 12},{y + 15}" fill="{pale}" '
                 f'stroke="{ink}" stroke-width="1.5"/>')
    else:
        # The player's side: a spool of thread in the player's ink.
        s.append(f'<rect x="{x - 12}" y="{y - 16}" width="24" height="5" rx="2" fill="{pencil}"/>')
        s.append(f'<rect x="{x - 12}" y="{y + 11}" width="24" height="5" rx="2" fill="{pencil}"/>')
        s.append(f'<rect x="{x - 9}" y="{y - 11}" width="18" height="22" fill="{ink}"/>')
        for k in range(4):
            yy = y - 8 + k * 5.5
            s.append(f'<line x1="{x - 9}" y1="{yy}" x2="{x + 9}" y2="{yy + 3}" stroke="{pale}" stroke-width="1"/>')
        s.append(f'<path d="M{x + 9},{y + 4} Q{x + 22},{y + 6} {x + 26},{y - 6}" fill="none" '
                 f'stroke="{ink}" stroke-width="2" stroke-linecap="round"/>')
    return "\n".join(s)


def frame(look, c):
    """The board frame: a round board, opponent above it, player below."""
    kind = look["frame"]
    s = [f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R}" fill="{c["board"]}"/>']
    if kind == "kraft":
        # A paper disc cut out and laid on the kraft, its edge drawn once in pencil.
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R}" fill="none" stroke="{c["pencil"]}" '
                 f'stroke-width="1.5"/>')
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R - 6}" fill="none" stroke="{c["graphite"]}" '
                 f'stroke-width="0.8" stroke-dasharray="1 5" stroke-linecap="round"/>')
    elif kind == "hoop":
        # An embroidery hoop: two wooden rings and a clasp at the top.
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R}" fill="none" stroke="{c["graphite"]}" stroke-width="5"/>')
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R + 5}" fill="none" stroke="{c["pencil"]}" stroke-width="1.2"/>')
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R - 3}" fill="none" stroke="{c["pencil"]}" stroke-width="1.2"/>')
    elif kind == "stitch":
        # A ring of running stitches, sewn round the board's edge.
        s.append(f'<circle cx="{CX}" cy="{CY}" r="{BOARD_R}" fill="none" stroke="{c["graphite"]}" '
                 f'stroke-width="2" stroke-dasharray="7 5" stroke-linecap="round"/>')
    return "\n".join(s)


def board_svg(look, mode, view, uid, ox=0, oy=0):
    c = {k: simulate(v, view) for k, v in look[mode].items()}
    white = simulate("#FFFFFF", view)
    you, them = c["you"], c["them"]
    out = [f'<g transform="translate({ox},{oy})">',
           f'<rect width="{W}" height="{H}" fill="{c["paper"]}"/>',
           f'<clipPath id="tri{uid}"><path d="{tri_path(CLOSED)}"/></clipPath>',
           f'<pattern id="hatch{uid}" width="5" height="5" patternUnits="userSpaceOnUse" '
           f'patternTransform="rotate(135)"><line x1="0" y1="0" x2="0" y2="5" '
           f'stroke="{c["them_pale"]}" stroke-width="1.2"/></pattern>',
           frame(look, c)]
    # Opponent across the board, the player's own place below it.
    port = portrait(CX, 42, them, c["them_pale"], c["card"], c["pencil"]).replace("#FFFFFF", white)
    out.append(port)
    out.append(portrait(CX, H - 42, you, c["you_pale"], c["card"], c["pencil"], face=False))
    # Closed triangle: hatched in the owner's pale ink, then cracked and scribbled.
    out.append(f'<path d="{tri_path(CLOSED)}" fill="url(#hatch{uid})"/>')
    for a, b in THEM_LINES:
        out.append(f'<path d="{thread(a, b)}" fill="none" stroke="{them}" stroke-width="3" stroke-linecap="round"/>')
    for a, b in YOU_LINES:
        out.append(f'<path d="{thread(a, b)}" fill="none" stroke="{you}" stroke-width="3" stroke-linecap="round"/>')
    out.append(scribble(CLOSED, them).replace("{id}", uid))
    out.append(crack(CLOSED, c["board"]))
    # Danger line: dashed in the player's ink.
    out.append(f'<path d="{thread(*DANGER)}" fill="none" stroke="{you}" stroke-width="3" '
               f'stroke-dasharray="7 5" stroke-linecap="round"/>')
    # Points: small ink circles, each with its own rune mark.
    runes = ["M-3,-3 L3,3", "M0,-4 L0,4 M0,0 L3,-3", "M-3,3 L0,-4 L3,3", "M-3,0 L3,0 M0,-4 L0,4",
             "M-3,-3 L0,0 L-3,3 M3,-3 L3,3", "M-3,4 L-3,-4 L3,0"]
    for i in range(6):
        x, y = pt(i)
        out.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="9" fill="{c["board"]}" stroke="{c["pencil"]}" stroke-width="2.2"/>')
        out.append(f'<path d="{runes[i]}" transform="translate({x:.1f},{y:.1f})" fill="none" '
                   f'stroke="{c["pencil"]}" stroke-width="1.4" stroke-linecap="round"/>')
    out.append("</g>")
    return "\n".join(out)


SWATCHES = ["paper", "board", "card", "you", "them", "you_pale", "them_pale", "pencil", "graphite"]


def swatch_row(look, mode, ox, oy):
    c = look[mode]
    s, x = [], ox + 8
    w = (W - 16) / len(SWATCHES)
    for k in SWATCHES:
        s.append(f'<rect x="{x:.1f}" y="{oy}" width="{w - 4:.1f}" height="22" rx="3" fill="{c[k]}" '
                 f'stroke="#888888" stroke-width="0.5"/>')
        x += w
    return "\n".join(s)


def write_sample(look):
    gap = 16
    total_w = 2 * W + gap
    body = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{total_w}" height="{H + 34}" '
            f'viewBox="0 0 {total_w} {H + 34}">']
    for k, mode in enumerate(["light", "dark"]):
        ox = k * (W + gap)
        body.append(board_svg(look, mode, "seen", f"{mode}", ox, 0))
        body.append(f'<rect x="{ox}" y="{H}" width="{W}" height="34" fill="{look[mode]["paper"]}"/>')
        body.append(swatch_row(look, mode, ox, H + 6))
    body.append("</svg>")
    with open(os.path.join(HERE, f"{look['id']}.svg"), "w") as f:
        f.write("\n".join(body) + "\n")


def write_check(look):
    scale, gap = 0.5, 8
    cw, ch = W * scale, H * scale
    total_w = len(VIEWS) * cw + (len(VIEWS) - 1) * gap
    total_h = 2 * ch + gap
    body = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{total_w:.0f}" height="{total_h:.0f}" '
            f'viewBox="0 0 {total_w:.0f} {total_h:.0f}">']
    for r, mode in enumerate(["light", "dark"]):
        for k, view in enumerate(VIEWS):
            ox, oy = k * (cw + gap), r * (ch + gap)
            body.append(f'<g transform="translate({ox:.1f},{oy:.1f}) scale({scale})">')
            body.append(board_svg(look, mode, view, f"{mode}{view}"))
            body.append("</g>")
    body.append("</svg>")
    with open(os.path.join(HERE, f"{look['id']}-check.svg"), "w") as f:
        f.write("\n".join(body) + "\n")


# ---------------------------------------------------------------------------
# Tables
# ---------------------------------------------------------------------------

def contrast_rows(look):
    """(kind, pair, target, light, dark). Targets: text 4.5, lines and marks 3."""
    you, them = look["you_name"], look["them_name"]
    rows = [
        ("Text", "Pencil on paper", 4.5, "pencil", "paper"),
        ("Text", "Pencil on card", 4.5, "pencil", "card"),
        ("Text", "Graphite on paper", 4.5, "graphite", "paper"),
        ("Text", "Graphite on card", 4.5, "graphite", "card"),
        ("Text", f"{you} on paper", 4.5, "you", "paper"),
        ("Text", f"{them} on paper", 4.5, "them", "paper"),
        ("Text", f"{you} on card", 4.5, "you", "card"),
        ("Text", f"{them} on card", 4.5, "them", "card"),
        ("Text", f"Paper on {them} (main button)", 4.5, "paper", "them"),
        ("Line", f"{you} on board", 3, "you", "board"),
        ("Line", f"{them} on board", 3, "them", "board"),
        ("Line", f"{you} on {them} pale (hatching)", 3, "you", "them_pale"),
        ("Line", f"{them} on {them} pale (hatching)", 3, "them", "them_pale"),
        ("Line", f"{you} on {you} pale (hatching)", 3, "you", "you_pale"),
        ("Line", f"{them} on {you} pale (hatching)", 3, "them", "you_pale"),
        ("Point", "Pencil on board", 3, "pencil", "board"),
        ("Point", "Pencil on paper", 3, "pencil", "paper"),
        ("Quiet", "Board on paper", None, "board", "paper"),
        ("Quiet", f"{you} pale on board", None, "you_pale", "board"),
        ("Quiet", f"{them} pale on board", None, "them_pale", "board"),
    ]
    out = []
    for kind, label, target, a, b in rows:
        vals = [cut2(contrast(look[m][a], look[m][b])) for m in ("light", "dark")]
        out.append((kind, label, target, *vals))
    return out


def separation_rows(look):
    out = []
    for view in VIEWS:
        row = [view]
        for m in ("light", "dark"):
            a, b = simulate(look[m]["you"], view), simulate(look[m]["them"], view)
            row += [cut2(contrast(a, b)), round(delta_e2000(a, b))]
        out.append(row)
    return out


def main():
    for look in LOOKS:
        write_sample(look)
        write_check(look)
        print(f"\n## {look['name']}\n")
        print("| Kind | Pair | Target | Light | Dark |\n| --- | --- | --- | --- | --- |")
        fails = []
        for kind, label, target, lt, dk in contrast_rows(look):
            t = "–" if target is None else f"{target:g}"
            print(f"| {kind} | {label} | {t} | {lt:.2f} | {dk:.2f} |")
            if target is not None and min(lt, dk) < target:
                fails.append(label)
        print("\n| View | Light: lightness ratio | Light: ΔE2000 | Dark: lightness ratio | Dark: ΔE2000 |")
        print("| --- | --- | --- | --- | --- |")
        for view, l1, e1, l2, e2 in separation_rows(look):
            print(f"| {view.capitalize()} | {l1:.2f} | {e1} | {l2:.2f} | {e2} |")
            # Targets: the two sides never turn into the same grey (1.8:1 in
            # lightness) and stay clearly apart in colour (CIEDE2000 15).
            if min(l1, l2) < SEPARATION_RATIO or min(e1, e2) < SEPARATION_DE:
                fails.append(f"sides apart, {view}")
        print("\nFAILS:" if fails else "\nEvery pair with a target meets it.", ", ".join(fails))


if __name__ == "__main__":
    main()
