"""Draw the rune-stone drafts of D-05 and check them.

Writes, next to this file:
  runes.svg          the 7 rune marks, large, light and dark
  <draft>.svg        a 7-point board on a 360 dp phone with that draft's
                     stones and a pebble, light and dark, and the 7 stones
                     and the pebble at twice their size
  sizes.svg          every draft on the smallest phone (320 dp) and on the
                     48 dp level card, light and dark
and prints the contrast and size tables used on ../stones.md.

Run from the repository root:  python3 docs/design/stones/draw.py
Needs only Python 3. The colours and the contrast maths come from
../looks/draw.py (Moss and Ember, decision 0003).
"""

import importlib.util
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.dont_write_bytecode = True  # leave no __pycache__ beside looks/draw.py

_spec = importlib.util.spec_from_file_location("looks", os.path.join(HERE, "..", "looks", "draw.py"))
looks = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(looks)

LOOK = next(l for l in looks.LOOKS if l["id"] == "moss-ember")
contrast, cut2 = looks.contrast, looks.cut2
MODES = ["light", "dark"]

# ---------------------------------------------------------------------------
# Seeded outlines. The app repeats this exactly, so a stone looks the same on
# every frame and every phone.
# ---------------------------------------------------------------------------


class Rand:
    """A 32-bit linear congruential generator (Numerical Recipes constants).

    The seed is mixed once, so seeds 1, 2, 3 ... give unrelated stones.
    """

    def __init__(self, seed):
        self.s = (seed * 2654435761 + 0x9E3779B9) & 0xFFFFFFFF
        self.next()
        self.next()

    def next(self):
        self.s = (self.s * 1664525 + 1013904223) & 0xFFFFFFFF
        return self.s / 4294967296


def wobble(rnd, amount):
    """Three gentle bumps round the outline: harmonics 2, 3 and 5."""
    a2, p2 = amount * (0.05 + 0.05 * rnd.next()), 2 * math.pi * rnd.next()
    a3, p3 = amount * (0.02 + 0.03 * rnd.next()), 2 * math.pi * rnd.next()
    a5, p5 = amount * (0.01 + 0.015 * rnd.next()), 2 * math.pi * rnd.next()
    return lambda t: 1 + a2 * math.cos(2 * t + p2) + a3 * math.cos(3 * t + p3) + a5 * math.cos(5 * t + p5)


N_OUTLINE = 12  # points round every outline


def outline_points(kind, seed, r):
    """The outline's points round (0, 0), y down, for a stone of size r dp."""
    rnd = Rand(seed)
    pts = []
    if kind == "standing":
        # An upright stone: taller than wide, a flat foot, leaning a little.
        k = wobble(rnd, 0.6)
        lean = math.radians((rnd.next() - 0.5) * 12)
        rx, ry = 0.84 * r, 1.12 * r
        for i in range(N_OUTLINE):
            t = 2 * math.pi * i / N_OUTLINE
            x, y = rx * k(t) * math.cos(t), ry * k(t) * math.sin(t)
            y = min(y, 0.8 * ry)
            pts.append((x * math.cos(lean) - y * math.sin(lean), x * math.sin(lean) + y * math.cos(lean)))
        return pts
    # A river stone: a little wider than tall, gently uneven all round.
    k = wobble(rnd, 1.0)
    for i in range(N_OUTLINE):
        t = 2 * math.pi * i / N_OUTLINE
        pts.append((1.08 * r * k(t) * math.cos(t), 0.92 * r * k(t) * math.sin(t)))
    return pts


def smooth_path(pts, ox=0.0, oy=0.0, scale=1.0):
    """A closed Catmull-Rom curve through the points, as cubic Beziers."""
    n = len(pts)
    p = [(ox + x * scale, oy + y * scale) for x, y in pts]
    d = [f"M{p[0][0]:.2f},{p[0][1]:.2f}"]
    for i in range(n):
        p0, p1, p2, p3 = p[i - 1], p[i], p[(i + 1) % n], p[(i + 2) % n]
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        d.append(f"C{c1[0]:.2f},{c1[1]:.2f} {c2[0]:.2f},{c2[1]:.2f} {p2[0]:.2f},{p2[1]:.2f}")
    return " ".join(d) + " Z"


# ---------------------------------------------------------------------------
# The 7 rune marks: short pen paths in a 12 by 12 box round (0, 0), y down,
# drawn for a stone of size 12. Rune i belongs to point i on every board, so a
# 5-point board uses the first five. None is a letter of any alphabet, none
# holds a triangle (closing one loses the game), none is a religious or
# national sign.
# ---------------------------------------------------------------------------


def _spiral():
    pts, t = [], 0.9
    b = 5.0 / (3 * math.pi)  # 1.5 turns out to a radius of 5
    while t <= 3 * math.pi + 1e-9:
        pts.append((b * t * math.cos(t), b * t * math.sin(t)))
        t += 0.25
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in pts)


RUNES = [
    ("Sprig", "M0,6 Q0.8,0 0,-6 M0,1.5 C-1.5,1.6 -4.2,0.2 -4.6,-2.6 C-2,-2.6 -0.5,-1 0,1.5 Z "
              "M0,-1.2 C1.5,-1.1 4.2,-2.4 4.6,-5.2 C2,-5.2 0.5,-3.6 0,-1.2 Z"),
    ("Snail", _spiral()),
    ("Bird", "M-6,0.5 Q-3,-4.5 0,1 Q3,-4.5 6,0.5"),
    ("Leaf", "M-3,3 C-3.5,-1.5 -0.5,-4.5 4.8,-4.8 C4.5,0.5 1.5,3.5 -3,3 Z M-3,3 L-5.6,5.6 M-3,3 L1.6,-1.6"),
    ("Sparkle", "M0,-6 Q0.9,-0.9 6,0 Q0.9,0.9 0,6 Q-0.9,0.9 -6,0 Q-0.9,-0.9 0,-6 Z"),
    ("Mushroom", "M-5.6,0 C-5.6,-6.4 5.6,-6.4 5.6,0 Z M-1.6,0 L-2,5.6 L2,5.6 L1.6,0"),
    ("Stream", "M-5.5,-1.5 q1.375,-2 2.75,0 t2.75,0 t2.75,0 t2.75,0 "
               "M-5.5,2.5 q1.375,-2 2.75,0 t2.75,0 t2.75,0 t2.75,0"),
]

# The smallest gap between two strokes of one rune, at size 12, in dp, before
# the stroke's own width: the snail's turns.
RUNE_PITCH = 2 * math.pi * 5.0 / (3 * math.pi)

# ---------------------------------------------------------------------------
# The drafts. Sizes in dp at 1 px per dp.
# ---------------------------------------------------------------------------

DRAFTS = [
    {"id": "river", "name": "A. River stone", "shape": "river", "sketch": False},
    {"id": "standing", "name": "B. Standing stone", "shape": "standing", "sketch": False},
    {"id": "sketched", "name": "C. Sketched stone", "shape": "river", "sketch": True},
]

# Each size: the board's radius, the points' circle, a stone's size r, the
# outline and rune strokes, the halo gap, and the lines' width.
SIZES = {
    "phone": {"board": 150, "poly": 118, "r": 12, "edge": 2.0, "rune": 1.6, "halo": 2.5, "line": 3.0},
    "small": {"board": 133, "poly": 105, "r": 12, "edge": 2.0, "rune": 1.6, "halo": 2.5, "line": 3.0},
    "card": {"board": 24, "poly": 18, "r": 5.5, "edge": 1.0, "rune": 0.9, "halo": 1.0, "line": 1.2},
}

DENSITIES = [("2x", 2.0), ("2.625x", 2.625)]  # px per dp: a plain phone, a common one

# One position on 7 points: a few lines each and a pebble on 2-6.
YOU_LINES = [(0, 2), (2, 5), (1, 3)]
THEM_LINES = [(0, 4), (3, 6), (1, 5)]
PEBBLE = (2, 6)


def poly_pt(i, n, cx, cy, rr):
    a = math.radians(-90 + 360 * i / n)
    return cx + rr * math.cos(a), cy + rr * math.sin(a)


def thread(p, q):
    (x1, y1), (x2, y2) = p, q
    sag = 0.035 * math.hypot(x2 - x1, y2 - y1)
    return f"M{x1:.1f},{y1:.1f} Q{(x1 + x2) / 2:.1f},{(y1 + y2) / 2 + sag:.1f} {x2:.1f},{y2:.1f}"


def stone(draft, i, x, y, size, c, uid):
    """Point i as a stone at (x, y): halo, fill, outline, rune."""
    r, edge, rune_w, halo = size["r"], size["edge"], size["rune"], size["halo"]
    pts = outline_points(draft["shape"], i + 1, r)
    d = smooth_path(pts, x, y)
    s = [f'<path d="{d}" fill="{c["board"]}" stroke="{c["board"]}" stroke-width="{edge + 2 * halo:.2f}" '
         f'stroke-linejoin="round"/>']
    # Below 8 dp (the level card) the sketched stone keeps one plain outline.
    if draft["sketch"] and r >= 8:
        # The outline goes round twice, like a pencil that didn't stop, with
        # hatched shade inside the lower right edge.
        cid = f"sh{uid}{i}"
        inner = smooth_path(pts, x - 0.12 * r, y - 0.12 * r, 0.84)
        s.append(f'<clipPath id="{cid}"><path d="{d} {inner}" clip-rule="evenodd"/></clipPath>')
        hatch = []
        for k in range(-4, 5):
            o = k * max(1.6, 0.36 * r)
            hatch.append(f"M{x + o - r:.2f},{y - r:.2f} L{x + o + r:.2f},{y + r:.2f}")
        s.append(f'<path d="{" ".join(hatch)}" stroke="{c["graphite"]}" stroke-width="{edge * 0.4:.2f}" '
                 f'clip-path="url(#{cid})"/>')
        second = outline_points(draft["shape"], i + 101, r * 1.04)
        second = second[3:] + second[:3]
        s.append(f'<path d="{d}" fill="none" stroke="{c["pencil"]}" stroke-width="{edge * 0.75:.2f}" '
                 f'stroke-linejoin="round"/>')
        s.append(f'<path d="{smooth_path(second, x, y)}" fill="none" stroke="{c["pencil"]}" '
                 f'stroke-width="{edge * 0.55:.2f}" stroke-linejoin="round"/>')
    else:
        s.append(f'<path d="{d}" fill="none" stroke="{c["pencil"]}" stroke-width="{edge:.2f}" '
                 f'stroke-linejoin="round"/>')
    k = r / 12 * (0.95 if draft["shape"] == "standing" else 1.0)
    s.append(f'<path d="{RUNES[i][1]}" transform="translate({x:.2f},{y:.2f}) scale({k:.4f})" fill="none" '
             f'stroke="{c["pencil"]}" stroke-width="{rune_w / k:.3f}" stroke-linecap="round" '
             f'stroke-linejoin="round"/>')
    return "\n".join(s)


PEBBLE_R = 0.55  # a pebble's size, as a share of a stone's


def pebble(x, y, size, c, uid, seed=7):
    """A pebble sitting on a blocked path: smaller than a stone, flat, hatched,
    with a tuft of moss on top. Graphite, never Pencil, and never a rune."""
    r = size["r"] * PEBBLE_R
    rnd = Rand(seed)
    k = wobble(rnd, 0.8)
    pts = [(1.25 * r * k(t) * math.cos(t), 0.8 * r * k(t) * math.sin(t))
           for t in (2 * math.pi * i / N_OUTLINE for i in range(N_OUTLINE))]
    d = smooth_path(pts, x, y)
    w = max(0.8, size["edge"] * 0.75)
    cid = f"pb{uid}"
    hatch = " ".join(f"M{x + o - 2 * r:.2f},{y + 2 * r:.2f} L{x + o + 2 * r:.2f},{y - 2 * r:.2f}"
                     for o in [j * max(1.0, 0.42 * r) for j in range(-8, 9)])
    tuft_y = y - 0.62 * r
    tuft = (f"M{x - 0.9 * r:.2f},{tuft_y + 0.25 * r:.2f} "
            f"Q{x - 0.5 * r:.2f},{tuft_y - 0.75 * r:.2f} {x - 0.05 * r:.2f},{tuft_y - 0.2 * r:.2f} "
            f"Q{x + 0.35 * r:.2f},{tuft_y - 0.9 * r:.2f} {x + 0.7 * r:.2f},{tuft_y + 0.1 * r:.2f} Z")
    return "\n".join([
        f'<path d="{d}" fill="{c["board"]}" stroke="{c["board"]}" stroke-width="{w + 2 * size["halo"]:.2f}"/>',
        f'<clipPath id="{cid}"><path d="{d}"/></clipPath>',
        f'<path d="{hatch}" stroke="{c["graphite"]}" stroke-width="{w * 0.55:.2f}" clip-path="url(#{cid})"/>',
        f'<path d="{d}" fill="none" stroke="{c["graphite"]}" stroke-width="{w:.2f}"/>',
        f'<path d="{tuft}" fill="{c["them_pale"]}" stroke="{c["graphite"]}" stroke-width="{w * 0.7:.2f}" '
        f'stroke-linejoin="round"/>',
    ])


def blocked_path(p, q, size, c):
    """The blocked line's path: a dotted Graphite guide, like the board's."""
    w = 1.2 if size["r"] >= 10 else 0.6
    dash = "1 4" if size["r"] >= 10 else "0.5 2"
    return (f'<path d="M{p[0]:.1f},{p[1]:.1f} L{q[0]:.1f},{q[1]:.1f}" stroke="{c["graphite"]}" '
            f'stroke-width="{w}" stroke-dasharray="{dash}" stroke-linecap="round"/>')


def board(draft, mode, size_key, cx, cy, uid, n=7):
    c = LOOK[mode]
    size = SIZES[size_key]
    br, rr = size["board"], size["poly"]
    edge = 1.5 if br > 40 else 0.75
    s = [f'<circle cx="{cx}" cy="{cy}" r="{br}" fill="{c["board"]}" stroke="{c["pencil"]}" stroke-width="{edge}"/>']
    if br > 40:
        s.append(f'<circle cx="{cx}" cy="{cy}" r="{br - 6}" fill="none" stroke="{c["graphite"]}" '
                 f'stroke-width="0.8" stroke-dasharray="1 5" stroke-linecap="round"/>')
    pt = [poly_pt(i, n, cx, cy, rr) for i in range(n)]
    for a, b in THEM_LINES:
        s.append(f'<path d="{thread(pt[a], pt[b])}" fill="none" stroke="{c["them"]}" stroke-width="{size["line"]}" '
                 f'stroke-linecap="round"/>')
    for a, b in YOU_LINES:
        s.append(f'<path d="{thread(pt[a], pt[b])}" fill="none" stroke="{c["you"]}" stroke-width="{size["line"]}" '
                 f'stroke-linecap="round"/>')
    a, b = PEBBLE
    s.append(blocked_path(pt[a], pt[b], size, c))
    s.append(pebble((pt[a][0] + pt[b][0]) / 2, (pt[a][1] + pt[b][1]) / 2, size, c, uid))
    for i in range(n):
        s.append(stone(draft, i, *pt[i], size, c, uid))
    return "\n".join(s)


def svg(w, h, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w:.0f}" height="{h:.0f}" '
            f'viewBox="0 0 {w:.0f} {h:.0f}">\n' + "\n".join(body) + "\n</svg>\n")


def write(name, text):
    with open(os.path.join(HERE, name), "w") as f:
        f.write(text)


PANEL_W, GAP = 360, 16


def write_draft(draft):
    """The board on a 360 dp phone, then the 7 stones and the pebble at twice
    their size, then one stone and the pebble side by side at actual size."""
    h = 548
    big = dict(SIZES["phone"], r=24, edge=3.0, rune=2.6, halo=3)
    body = []
    for k, mode in enumerate(MODES):
        c, ox = LOOK[mode], k * (PANEL_W + GAP)
        uid = f"{draft['id']}{mode}"
        body.append(f'<g transform="translate({ox},0)">')
        body.append(f'<rect width="{PANEL_W}" height="{h}" fill="{c["paper"]}"/>')
        body.append(board(draft, mode, "phone", 180, 168, uid))
        body.append(f'<rect x="8" y="334" width="{PANEL_W - 16}" height="206" rx="10" fill="{c["board"]}"/>')
        for i in range(7):
            x, y = (60 + 80 * i, 374) if i < 4 else (100 + 80 * (i - 4), 434)
            body.append(stone(draft, i, x, y, big, c, f"big{uid}"))
        # The pebble between two stones, all twice their size, on a blocked path.
        body.append(blocked_path((90, 500), (270, 500), big, c))
        body.append(stone(draft, 0, 60, 500, big, c, f"cmp{uid}"))
        body.append(pebble(180, 500, big, c, f"cmp{uid}"))
        body.append(stone(draft, 3, 300, 500, big, c, f"cmp2{uid}"))
        body.append("</g>")
    write(f"{draft['id']}.svg", svg(2 * PANEL_W + GAP, h, body))


def write_runes():
    """The 7 marks, large, on a plain stone circle, light and dark."""
    cell, pad = 64, 8
    w = 7 * cell + 2 * pad
    body = []
    for k, mode in enumerate(MODES):
        c, oy = LOOK[mode], k * (cell + 2 * pad)
        body.append(f'<rect y="{oy}" width="{w}" height="{cell + 2 * pad}" fill="{c["board"]}"/>')
        for i, (_, d) in enumerate(RUNES):
            x, y = pad + cell * i + cell / 2, oy + pad + cell / 2
            body.append(f'<path d="{d}" transform="translate({x},{y}) scale(4)" fill="none" stroke="{c["pencil"]}" '
                        f'stroke-width="0.45" stroke-linecap="round" stroke-linejoin="round"/>')
    write("runes.svg", svg(w, 2 * (cell + 2 * pad), body))


CARD_ZOOM = 3


def write_sizes():
    """Per draft: the smallest phone's board, then the 48 dp card at actual
    size and enlarged three times."""
    bw, bh = 320, 290
    cw = 48 * CARD_ZOOM + 24 + 48 + 16
    pw = bw + cw
    body = []
    for row, draft in enumerate(DRAFTS):
        for k, mode in enumerate(MODES):
            c = LOOK[mode]
            ox, oy = k * (pw + GAP), row * (bh + GAP)
            uid = f"sz{draft['id']}{mode}"
            body.append(f'<g transform="translate({ox},{oy})">')
            body.append(f'<rect width="{pw}" height="{bh}" fill="{c["paper"]}"/>')
            body.append(board(draft, mode, "small", 160, bh / 2, uid))
            # The level card, at 1 px per dp, then three times.
            body.append(f'<rect x="{bw + 4}" y="{bh / 2 - 32}" width="56" height="64" rx="6" fill="{c["card"]}"/>')
            body.append(board(draft, mode, "card", bw + 32, bh / 2 - 4, uid + "c1"))
            zx = bw + 72
            body.append(f'<g transform="translate({zx},{bh / 2 - 24 * CARD_ZOOM}) scale({CARD_ZOOM})">')
            body.append(f'<rect width="48" height="48" fill="{c["card"]}"/>')
            body.append(board(draft, mode, "card", 24, 24, uid + "c3"))
            body.append("</g></g>")
    write("sizes.svg", svg(2 * pw + GAP, 3 * bh + 2 * GAP, body))


# ---------------------------------------------------------------------------
# Tables
# ---------------------------------------------------------------------------

def contrast_rows():
    """(what, pair, target, light, dark)."""
    rows = [
        ("Stone outline and rune", "Pencil on board", 3, "pencil", "board"),
        ("Stone at a hatched corner", "Pencil on Ember pale", 3, "pencil", "you_pale"),
        ("Stone at a hatched corner", "Pencil on Moss pale", 3, "pencil", "them_pale"),
        ("Sketched stone's shade", "Graphite on board", 3, "graphite", "board"),
        ("Pebble outline, hatching, path", "Graphite on board", 3, "graphite", "board"),
        ("Pebble path across hatching", "Graphite on Ember pale", 3, "graphite", "you_pale"),
        ("Pebble path across hatching", "Graphite on Moss pale", 3, "graphite", "them_pale"),
        ("Pebble's moss tuft (quiet)", "Moss pale on board", None, "them_pale", "board"),
        ("Where a line meets a stone (quiet; the halo parts them)", "Pencil on Moss", None, "pencil", "them"),
        ("Where a line meets a stone (quiet; the halo parts them)", "Pencil on Ember", None, "pencil", "you"),
    ]
    out = []
    for what, pair, target, a, b in rows:
        vals = [cut2(contrast(LOOK[m][a], LOOK[m][b])) for m in MODES]
        out.append((what, pair, target, *vals))
    return out


def size_rows():
    """(where, stone width, rune height, rune stroke, smallest gap) in dp."""
    out = []
    for key, where in [("phone", "360 dp phone"), ("small", "320 dp phone"), ("card", "48 dp level card")]:
        s = SIZES[key]
        k = s["r"] / 12
        rr = s["poly"]
        neighbour = 2 * rr * math.sin(math.pi / 7)
        out.append({
            "where": where,
            "stone": 2 * 1.08 * s["r"],
            "rune": 12 * k,
            "stroke": s["rune"],
            "gap": RUNE_PITCH * k - s["rune"],
            "apart": neighbour - 2 * 1.08 * s["r"] * 1.1,
        })
    return out


def main():
    write_runes()
    for draft in DRAFTS:
        write_draft(draft)
    write_sizes()

    print("| What | Pair | Target | Light | Dark |\n| --- | --- | --- | --- | --- |")
    fails = []
    for what, pair, target, lt, dk in contrast_rows():
        t = "–" if target is None else f"{target:g}"
        print(f"| {what} | {pair} | {t} | {lt:.2f} | {dk:.2f} |")
        if target is not None and min(lt, dk) < target:
            fails.append(pair)
    print("\nFAILS: " + ", ".join(fails) if fails else "\nEvery pair with a target meets it.")

    head = " | ".join(f"Gap at {n}" for n, _ in DENSITIES)
    print(f"\n| Where | Stone width | Rune height | Rune stroke | Smallest gap in a rune | {head} | Space between stones |")
    print("| --- | --- | --- | --- | --- | " + " | ".join("---" for _ in DENSITIES) + " | --- |")
    for r in size_rows():
        px = " | ".join(f"{r['gap'] * d:.1f} px" for _, d in DENSITIES)
        print(f"| {r['where']} | {r['stone']:.0f} dp | {r['rune']:.1f} dp | {r['stroke']:.1f} dp | "
              f"{r['gap']:.2f} dp | {px} | {r['apart']:.0f} dp |")


if __name__ == "__main__":
    main()
