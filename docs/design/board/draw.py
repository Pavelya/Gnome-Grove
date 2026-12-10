"""Draw Sixth Stone's board, pieces and frames for D-01, and check them.

Writes, next to this file:
  boards.svg   every board state on a 360 dp phone, light and dark
  card.svg     the board on the 48 dp level card, at actual size and enlarged,
               without runes (chosen) and with them (not chosen)
  sizes.svg    one board with its measurements marked
and prints the tables used on ../board.md.

With --canvas DIR it also writes the canvas: DIR/project/canvas.json and one
DIR/project/<Frame>.dc.html per frame, light and dark, ready to publish to the
"Sixth Stone canvas" artifact, with two game-feel directions for the owner to
choose between.

Run from the repository root:  python3 docs/design/board/draw.py [--canvas DIR]
Needs only Python 3. The colours, stones, runes and pebble come from
../looks/draw.py (decision 0003) and ../stones/draw.py (D-05).
"""

import datetime
import html
import importlib.util
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.dont_write_bytecode = True  # leave no __pycache__ beside the other scripts


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, "..", *path))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


stones = _load("stones", ["stones", "draw.py"])
looks = stones.looks
LOOK = stones.LOOK
MODES = ["light", "dark"]
STANDING = next(d for d in stones.DRAFTS if d["id"] == "standing")
WHITE = "#FFFFFF"

# ---------------------------------------------------------------------------
# Sizes, in dp. "phone" is a 360 dp phone, "small" a 320 dp one, "card" the
# 48 dp board picture on the level card.
# ---------------------------------------------------------------------------

SIZES = {
    "phone": dict(stones.SIZES["phone"], guide=6, frame=1.5, fog=1.2, fog_gap=1.6, runes=True),
    "small": dict(stones.SIZES["small"], guide=6, frame=1.5, fog=1.2, fog_gap=1.6, runes=True),
    # The level card draws its stones smaller and without runes (see card.svg).
    "card": dict(stones.SIZES["card"], r=4.5, edge=1.0, halo=1.0, line=1.2, guide=None, frame=0.75,
                 fog=0.6, fog_gap=0.8, runes=False),
    # D-05's card size, with runes: drawn only to compare.
    "card_runes": dict(stones.SIZES["card"], guide=None, frame=0.75, fog=0.6, fog_gap=0.8, runes=True),
}

SAG = 0.035            # a thread's sag, as a share of its length
DANGER_DASH = (8, 6)   # dash and gap of a danger line, flat ends
TOUCH = 72             # touch circle round each stone
HATCH_GAP = 5          # space between hatch lines in a closed triangle
HATCH_W = 1.2
SCRIBBLE_W = 1.6
SCRIBBLE_ROW = 11
CRACK_W = 2.2
DRAG_W = 1.5
GUIDE_W, GUIDE_DASH = 0.8, (1, 5)


def poly_pt(i, n, cx, cy, rr):
    """Point i of n on a circle, numbered clockwise from the top."""
    a = math.radians(-90 + 360 * i / n)
    return cx + rr * math.cos(a), cy + rr * math.sin(a)


def thread(p, q):
    (x1, y1), (x2, y2) = p, q
    sag = SAG * math.hypot(x2 - x1, y2 - y1)
    return f"M{x1:.1f},{y1:.1f} Q{(x1 + x2) / 2:.1f},{(y1 + y2) / 2 + sag:.1f} {x2:.1f},{y2:.1f}"


def stone(i, x, y, size, c, uid):
    s = stones.stone(STANDING, i, x, y, size, c, uid)
    if not size["runes"]:
        s = "\n".join(s.split("\n")[:-1])  # the rune is drawn last
    return s


# ---------------------------------------------------------------------------
# Board states. Lines are pairs (a, b), a < b. "you" is Ember (the player),
# "them" Moss (the gnome or the boss).
# ---------------------------------------------------------------------------


def norm(lines):
    return [tuple(sorted(l)) for l in lines]


class State:
    def __init__(self, n, you=(), them=(), fog=(), pebbles=(), closed=None, danger=False, drag=None):
        self.n = n
        self.you, self.them, self.fog = norm(you), norm(them), norm(fog)
        self.pebbles = norm(pebbles)
        self.closed = closed            # (owner, (a, b, c)) or None
        self.drag = drag                # (from point, (dx, dy) of the finger from the board centre)
        drawn = set(self.you + self.them + self.fog + self.pebbles)
        assert len(drawn) == len(self.you) + len(self.them) + len(self.fog) + len(self.pebbles), "a line twice"
        self.free = [(a, b) for a in range(n) for b in range(a + 1, n) if (a, b) not in drawn]
        self.danger = self.danger_lines() if danger else []
        self.check()

    def triangles(self, lines):
        s = set(lines)
        return [(a, b, c) for a in range(self.n) for b in range(a + 1, self.n) for c in range(b + 1, self.n)
                if {(a, b), (a, c), (b, c)} <= s]

    def danger_lines(self):
        """Free lines that would close one of the player's triangles. Fogged
        lines are the opponent's, so they never take part."""
        return [l for l in self.free if self.triangles(self.you + [l])]

    def check(self):
        mine = self.triangles(self.you)
        theirs = self.triangles(self.them + self.fog)
        want_mine = [self.closed[1]] if self.closed and self.closed[0] == "you" else []
        want_theirs = [self.closed[1]] if self.closed and self.closed[0] == "them" else []
        assert mine == want_mine, f"player's triangles {mine}"
        assert theirs == want_theirs, f"opponent's triangles {theirs}"


def board(state, mode, size_key, cx, cy, uid):
    """The round board and everything on it, centred at (cx, cy). Drawn in
    this order: board, edge and guide, hatching, pebble paths, fogged lines,
    the opponent's lines, the player's lines, danger lines, scribble and crack,
    the dragged line, pebbles, stones."""
    c = LOOK[mode]
    size = SIZES[size_key]
    br, rr, n = size["board"], size["poly"], state.n
    pt = [poly_pt(i, n, cx, cy, rr) for i in range(n)]
    s = [f'<circle cx="{cx}" cy="{cy}" r="{br}" fill="{c["board"]}" stroke="{c["pencil"]}" '
         f'stroke-width="{size["frame"]}"/>']
    if size["guide"]:
        s.append(f'<circle cx="{cx}" cy="{cy}" r="{br - size["guide"]}" fill="none" stroke="{c["graphite"]}" '
                 f'stroke-width="{GUIDE_W}" stroke-dasharray="{GUIDE_DASH[0]} {GUIDE_DASH[1]}" '
                 f'stroke-linecap="round"/>')
    tri_d = None
    if state.closed:
        owner, tri = state.closed
        tri_d = "M" + " L".join(f"{pt[i][0]:.1f},{pt[i][1]:.1f}" for i in tri) + " Z"
        pale = c["you_pale"] if owner == "you" else c["them_pale"]
        s.append(f'<clipPath id="tri{uid}"><path d="{tri_d}"/></clipPath>')
        xs, ys = [pt[i][0] for i in tri], [pt[i][1] for i in tri]
        hatch = []
        span = max(xs) - min(xs) + max(ys) - min(ys)
        k = -span
        while k < span:
            x0 = min(xs) + k
            hatch.append(f"M{x0:.1f},{max(ys):.1f} L{x0 + max(ys) - min(ys):.1f},{min(ys):.1f}")
            k += HATCH_GAP * math.sqrt(2)
        s.append(f'<path d="{" ".join(hatch)}" stroke="{pale}" stroke-width="{HATCH_W}" '
                 f'clip-path="url(#tri{uid})"/>')
    for a, b in state.pebbles:
        s.append(stones.blocked_path(pt[a], pt[b], size, c))
    for a, b in state.fog:
        # A pencil line gone over twice: two thin Graphite strokes, so it is
        # told apart from the inks by its shape, not only its colour.
        (x1, y1), (x2, y2) = pt[a], pt[b]
        L = math.hypot(x2 - x1, y2 - y1)
        nx, ny = -(y2 - y1) / L, (x2 - x1) / L
        for side in (-0.5, 0.5):
            o = side * size["fog_gap"]
            s.append(f'<path d="{thread((x1 + nx * o, y1 + ny * o), (x2 + nx * o, y2 + ny * o))}" fill="none" '
                     f'stroke="{c["graphite"]}" stroke-width="{size["fog"]}" stroke-linecap="round"/>')
    for lines, ink in ((state.them, c["them"]), (state.you, c["you"])):
        for a, b in lines:
            s.append(f'<path d="{thread(pt[a], pt[b])}" fill="none" stroke="{ink}" stroke-width="{size["line"]}" '
                     f'stroke-linecap="round"/>')
    for a, b in state.danger:
        s.append(f'<path d="{thread(pt[a], pt[b])}" fill="none" stroke="{c["you"]}" stroke-width="{size["line"]}" '
                 f'stroke-dasharray="{DANGER_DASH[0]} {DANGER_DASH[1]}" stroke-linecap="butt"/>')
    if state.closed:
        owner, tri = state.closed
        ink = c["you"] if owner == "you" else c["them"]
        xs, ys = [pt[i][0] for i in tri], [pt[i][1] for i in tri]
        x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
        zz, k, y = [], 0, y0 + 10
        while y < y1 - 4:
            zz.append((x0 + 6 if k % 2 == 0 else x1 - 6, y))
            y += SCRIBBLE_ROW
            k += 1
        d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in zz)
        s.append(f'<path d="{d}" fill="none" stroke="{ink}" stroke-width="{SCRIBBLE_W}" stroke-linejoin="round" '
                 f'stroke-linecap="round" clip-path="url(#tri{uid})"/>')
        # A jagged crack from the first corner to the middle of the far side.
        (ax, ay) = pt[tri[0]]
        bx, by = (pt[tri[1]][0] + pt[tri[2]][0]) / 2, (pt[tri[1]][1] + pt[tri[2]][1]) / 2
        L = math.hypot(bx - ax, by - ay)
        nx, ny = -(by - ay) / L, (bx - ax) / L
        cr = []
        for j in range(7):
            t = j / 6
            off = (5 if j % 2 else -5) if 0 < j < 6 else 0
            cr.append((ax + (bx - ax) * t + nx * off, ay + (by - ay) * t + ny * off))
        d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in cr)
        s.append(f'<path d="{d}" fill="none" stroke="{c["board"]}" stroke-width="{CRACK_W}" '
                 f'stroke-linejoin="miter"/>')
    if state.drag:
        a, (dx, dy) = state.drag
        fx, fy = cx + dx, cy + dy
        s.append(f'<path d="M{pt[a][0]:.1f},{pt[a][1]:.1f} L{fx:.1f},{fy:.1f}" stroke="{c["graphite"]}" '
                 f'stroke-width="{DRAG_W}" stroke-linecap="round"/>')
        # The finger: a soft round mark where it presses.
        s.append(f'<circle cx="{fx:.1f}" cy="{fy:.1f}" r="14" fill="{c["graphite"]}" fill-opacity="0.18"/>')
    for k, (a, b) in enumerate(state.pebbles):
        s.append(stones.pebble((pt[a][0] + pt[b][0]) / 2, (pt[a][1] + pt[b][1]) / 2, size, c, f"{uid}p{k}"))
    for i in range(n):
        s.append(stone(i, *pt[i], size, c, uid))
    return "\n".join(s)


# ---------------------------------------------------------------------------
# Stand-in pictures. The real gnome and bosses come from the picture sheets
# (illustrations.md, V-01); these only hold their place. Drawn in a 100 by 100
# box in the four light inks plus white, as the pictures are.
# ---------------------------------------------------------------------------


def gnome(c):
    m, mp, ep, pen = LOOK["light"]["them"], LOOK["light"]["them_pale"], LOOK["light"]["you_pale"], \
        LOOK["light"]["pencil"]
    return "\n".join([
        f'<ellipse cx="50" cy="92" rx="28" ry="4" fill="{mp}"/>',
        f'<path d="M26,60 Q27,88 50,92 Q73,88 74,60 Q62,70 50,68 Q38,70 26,60 Z" fill="{mp}" stroke="{m}" '
        f'stroke-width="2" stroke-linejoin="round"/>',
        f'<path d="M20,54 Q30,22 50,12 Q70,4 82,14 Q70,15 67,24 Q76,38 80,54 Q50,60 20,54 Z" fill="{m}"/>',
        f'<circle cx="40" cy="60" r="6" fill="{WHITE}" stroke="{m}" stroke-width="1.5"/>',
        f'<circle cx="60" cy="60" r="6" fill="{WHITE}" stroke="{m}" stroke-width="1.5"/>',
        f'<circle cx="41" cy="61" r="2.5" fill="{pen}"/>',
        f'<circle cx="61" cy="61" r="2.5" fill="{pen}"/>',
        f'<circle cx="50" cy="69" r="6" fill="{ep}" stroke="{m}" stroke-width="1.5"/>',
    ])


def wisp(c):
    m, mp, e, pen = LOOK["light"]["them"], LOOK["light"]["them_pale"], LOOK["light"]["you"], LOOK["light"]["pencil"]
    return "\n".join([
        f'<ellipse cx="50" cy="94" rx="22" ry="3.5" fill="{mp}"/>',
        f'<path d="M50,8 Q62,8 66,16" fill="none" stroke="{m}" stroke-width="3" stroke-linecap="round"/>',
        f'<rect x="61" y="16" width="10" height="12" rx="2.5" fill="{e}"/>',
        f'<path d="M50,8 Q54,30 70,44 Q84,60 73,77 Q63,90 50,90 Q37,90 27,77 Q16,60 30,44 Q46,30 50,8 Z" '
        f'fill="{m}"/>',
        f'<ellipse cx="40" cy="58" rx="7" ry="8" fill="{WHITE}"/>',
        f'<ellipse cx="60" cy="58" rx="7" ry="8" fill="{WHITE}"/>',
        f'<circle cx="42" cy="60" r="3" fill="{pen}"/>',
        f'<circle cx="58" cy="60" r="3" fill="{pen}"/>',
        f'<path d="M31,49 L48,54 L48,47 Z M69,49 L52,54 L52,47 Z" fill="{m}"/>',
        f'<path d="M40,74 Q50,80 61,71" fill="none" stroke="{WHITE}" stroke-width="2.4" stroke-linecap="round"/>',
    ])


PICTURES = {"gnome": gnome, "wisp": wisp}


def picture(kind, mode, d, uid):
    """The opponent's round picture, d dp across, on the Card colour."""
    c = LOOK[mode]
    inner = PICTURES[kind](c)
    if mode == "dark":
        # The core's picture script makes the dark versions; here the light inks
        # sit on a light disc so the stand-in stays readable in dark frames.
        disc = LOOK["light"]["card"]
    else:
        disc = c["card"]
    return (f'<svg width="{d}" height="{d}" viewBox="0 0 {d} {d}" aria-hidden="true" style="display: block">'
            f'<circle cx="{d / 2}" cy="{d / 2}" r="{d / 2 - 1}" fill="{disc}" stroke="{c["pencil"]}" '
            f'stroke-width="1.5"/>'
            f'<g transform="translate({d * 0.1:.1f},{d * 0.08:.1f}) scale({d * 0.008:.3f})">{inner}</g></svg>')


def spool(c, s=24):
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" aria-hidden="true" style="display: block">'
            f'<rect x="5" y="3" width="14" height="3" rx="1.5" fill="{c["pencil"]}"/>'
            f'<rect x="5" y="18" width="14" height="3" rx="1.5" fill="{c["pencil"]}"/>'
            f'<rect x="7" y="6" width="10" height="12" fill="{c["you"]}"/>'
            f'<path d="M7,9 L17,10.5 M7,12 L17,13.5 M7,15 L17,16.5" stroke="{c["you_pale"]}" stroke-width="1"/>'
            f'</svg>')


def scissors(color, s=28):
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" aria-hidden="true" style="display: block">'
            f'<path d="M6 3.5 a3 3 0 1 0 .01 0 M6 14.5 a3 3 0 1 0 .01 0 M8.4 8.2 L20 17.5 M8.4 15.8 L20 6.5" '
            f'fill="none" stroke="{color}" stroke-width="1.8" stroke-linecap="round"/></svg>')


def pause_icon(color):
    return (f'<svg width="28" height="28" viewBox="0 0 24 24" aria-hidden="true" style="display: block">'
            f'<path d="M12 2.5 q9.5 .3 9.5 9.5 q-.3 9.5 -9.5 9.5 q-9.5 -.3 -9.5 -9.5 q.3 -9.3 9.5 -9.5 '
            f'M9.5 8 q-.3 4 0 8 M14.5 8 q.3 4 0 8" fill="none" stroke="{color}" stroke-width="1.8" '
            f'stroke-linecap="round" stroke-linejoin="round"/></svg>')


def star(color, filled, s=16):
    f = color if filled else "none"
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 16 16" aria-hidden="true" style="display: block">'
            f'<path d="M8 1.2 L9.9 5.6 L14.6 6 L11 9.1 L12.1 13.8 L8 11.3 L3.9 13.8 L5 9.1 L1.4 6 L6.1 5.6 Z" '
            f'fill="{f}" stroke="{color}" stroke-width="1.3" stroke-linejoin="round"/></svg>')


def underline(color, w):
    """The turn mark: a short thread under the name of the side to move."""
    return (f'<svg width="{w}" height="8" viewBox="0 0 {w} 8" aria-hidden="true" '
            f'style="display: block; position: absolute; left: -3px; bottom: -6px; overflow: visible">'
            f'<path d="M2 5 Q{w * 0.4:.1f} 1 {w * 0.7:.1f} 4 T{w - 2} 3" fill="none" stroke="{color}" '
            f'stroke-width="2.2" stroke-linecap="round"/></svg>')


# ---------------------------------------------------------------------------
# Frames
# ---------------------------------------------------------------------------

FONTS = ("https://fonts.googleapis.com/css2?family=Figtree:wght@400;500;700;800"
         "&family=Fraunces:opsz,wght@9..144,600&display=block")

GAME_FRAMES = [
    {
        "id": "Empty5", "title": "An empty board, 5 points", "label": "Level 4",
        "state": State(5), "turn": "you", "opp": "gnome", "name": "Gnome",
        "note": "Your turn. Drag from one stone to another.",
    },
    {
        "id": "Empty6", "title": "An empty board, 6 points", "label": "Level 7",
        "state": State(6), "turn": "you", "opp": "gnome", "name": "Gnome",
        "note": "Your turn. Drag from one stone to another.",
    },
    {
        "id": "Empty7", "title": "An empty board, 7 points", "label": "Free play",
        "state": State(7), "turn": "you", "opp": "gnome", "name": "Gnome", "charms": 0,
        "note": "Your turn. Drag from one stone to another.",
    },
    {
        "id": "Play", "title": "A game in play: the player drags a line", "label": "Level 7",
        "state": State(6, you=[(0, 3), (1, 4), (2, 5)], them=[(0, 2), (1, 3), (4, 5), (1, 5)],
                       drag=(4, (6, 50))),
        "turn": "you", "opp": "gnome", "name": "Gnome",
        "note": "Your turn.",
    },
    {
        "id": "Danger", "title": "Danger lines", "label": "Level 7",
        "state": State(6, you=[(0, 3), (1, 4), (2, 5), (3, 5)], them=[(0, 2), (1, 3), (4, 5), (1, 5), (0, 4)],
                       danger=True),
        "turn": "you", "opp": "gnome", "name": "Gnome",
        "note": "A dashed line would close your own triangle.",
    },
    {
        "id": "ClosedThem", "title": "A closed triangle: the gnome's", "label": "Level 7",
        "state": State(6, you=[(0, 3), (3, 5), (2, 3)], them=[(0, 1), (1, 2), (2, 4), (1, 4)],
                       closed=("them", (1, 2, 4))),
        "turn": None, "opp": "gnome", "name": "Gnome",
        "note": "The gnome closed a triangle. You win!",
    },
    {
        "id": "ClosedYou", "title": "A closed triangle: the player's", "label": "Level 7",
        "state": State(6, you=[(0, 3), (3, 5), (0, 5), (1, 4)], them=[(0, 2), (1, 3), (4, 5), (2, 4)],
                       closed=("you", (0, 3, 5))),
        "turn": None, "opp": "gnome", "name": "Gnome",
        "note": "You closed a triangle.",
    },
    {
        "id": "Fog", "title": "Fogged lines, with the boss across the board", "label": "Level 15: boss",
        "state": State(6, you=[(0, 2), (1, 5), (3, 5), (2, 4)], them=[(0, 1), (3, 4)], fog=[(2, 5), (0, 4), (1, 3)],
                       danger=True),
        "turn": "you", "opp": "wisp", "name": "Bog Wisp", "round": 2,
        "note": "Grey lines are Bog Wisp's, hidden in fog.",
    },
    {
        "id": "Pebble", "title": "A pebble on a path", "label": "Level 3",
        "state": State(6, you=[(0, 3), (4, 5)], them=[(0, 1), (3, 4), (1, 2)], pebbles=[(2, 5)]),
        "turn": "you", "opp": "gnome", "name": "Gnome",
        "note": "A pebble blocks its path: nobody can draw it.",
    },
]

MEASURE_H = 2760  # the measurement sheet's height

PHONE = {"w": 360, "h": 800, "size": "phone", "pic": 104}
SMALL = {"w": 320, "h": 568, "size": "small", "pic": 64}


def frame_html(title, body, w, h, mode):
    c = LOOK[mode]
    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>{html.escape(title)}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="{html.escape(FONTS)}">
<style>
body{{margin:0}}
</style>
</helmet>
<div style="position: relative; width: {w}px; height: {h}px; overflow: hidden; background-color: {c["paper"]}; font-family: Figtree, system-ui, sans-serif; color: {c["pencil"]}">{body}</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":{w},"height":{h}}}}}'>
class Component extends DCLogic {{
renderVals() {{
return {{}};
}}
}}
</script>
</body>
</html>
"""


def board_label(st):
    parts = [f"The board, {st.n} points"]
    if st.you or st.them:
        parts.append(f"{len(st.you)} of your lines, {len(st.them)} of the opponent's")
    if st.fog:
        parts.append(f"{len(st.fog)} fogged")
    if st.danger:
        parts.append(f"{len(st.danger)} danger lines")
    if st.pebbles:
        parts.append(f"{len(st.pebbles)} pebble")
    if st.closed:
        parts.append("a closed triangle")
    return ", ".join(parts)


def game_body(f, mode, dev, uid):
    c = LOOK[mode]
    W, H, small = dev["w"], dev["h"], dev is SMALL
    st = f["state"]
    size = SIZES[dev["size"]]
    top = 8 if small else 24
    out = []
    # Top row: pause, the level, a boss's rounds.
    out.append(f'<button type="button" aria-label="Pause" style="position: absolute; left: 4px; top: {top}px; '
               f'width: 48px; height: 48px; border: none; background: transparent; padding: 0; display: flex; '
               f'align-items: center; justify-content: center">{pause_icon(c["pencil"])}</button>')
    out.append(f'<div style="position: absolute; left: 60px; right: 60px; top: {top + 14}px; text-align: center; '
               f'font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">'
               f'{html.escape(f["label"])}</div>')
    if f.get("round"):
        pips = "".join(
            f'<span style="width: 10px; height: 10px; border-radius: 5px; box-sizing: border-box; '
            f'border: 1.5px solid {c["you"]}; background: {c["you"] if k < f["round"] - 1 else "transparent"}">'
            f'</span>' for k in range(3))
        out.append(f'<div role="img" aria-label="Round {f["round"]} of 3, 1 won" style="position: absolute; '
                   f'right: 18px; top: {top + 19}px; display: flex; gap: 6px">{pips}</div>')
    # The opponent's place, across the board.
    pic = dev["pic"]
    pic_top = top + 48 + (4 if small else 4)
    out.append(f'<div style="position: absolute; left: {(W - pic) / 2}px; top: {pic_top}px">'
               f'{picture(f["opp"], mode, pic, uid)}</div>')
    name_top = pic_top + pic + 4
    them_turn = f["turn"] == "them"
    ul = underline(c["them"], 12 * len(f["name"]) + 6) if them_turn else ""
    out.append(f'<div style="position: absolute; left: 0; right: 0; top: {name_top}px; text-align: center">'
               f'<span style="position: relative; font-weight: 700; font-size: 20px; line-height: 28px; '
               f'color: {c["them"]}">{html.escape(f["name"])}{ul}</span></div>')
    # The board.
    bh = 2 * size["board"] + 8
    board_top = name_top + 28 + (4 if small else 8)
    cy = bh / 2
    out.append(f'<div style="position: absolute; left: 0; top: {board_top}px"><svg width="{W}" height="{bh}" '
               f'viewBox="0 0 {W} {bh}" role="img" aria-label="{html.escape(board_label(st))}" '
               f'style="display: block; overflow: visible">{board(st, mode, dev["size"], W / 2, cy, uid)}</svg></div>')
    # The player's place, below the board.
    you_top = board_top + bh + (4 if small else 10)
    ul = underline(c["you"], 44) if f["turn"] == "you" else ""
    free = len(st.free)
    out.append(f'<div style="position: absolute; left: 16px; right: 16px; top: {you_top}px; display: flex; '
               f'align-items: center; justify-content: space-between">'
               f'<div style="display: flex; align-items: center; gap: 8px">{spool(c)}'
               f'<span style="position: relative; font-weight: 700; font-size: 20px; line-height: 28px; '
               f'color: {c["you"]}">You{ul}</span></div>'
               f'<div style="display: flex; align-items: baseline; gap: 6px">'
               f'<span style="font-weight: 800; font-size: 20px; line-height: 28px; font-feature-settings: \'tnum\'; '
               f'color: {c["pencil"]}">{free}</span><span style="font-weight: 700; font-size: 14px; '
               f'line-height: 20px; color: {c["graphite"]}">free lines</span></div></div>')
    if not small:
        out.append(f'<div style="position: absolute; left: 24px; right: 24px; top: {you_top + 44}px; '
                   f'text-align: center; font-weight: 500; font-size: 16px; line-height: 24px; color: {c["pencil"]}">'
                   f'{html.escape(f["note"])}</div>')
    # The tool bar: the charm the player brought.
    if f.get("charms", 1):
        name = f.get("charm", "Snip")
        bar_top = H - (24 if small else 40) - 56
        icon = scissors(c["pencil"]) if name == "Snip" else firefly(c)
        out.append(f'<div role="toolbar" aria-label="Charms" style="position: absolute; left: 0; right: 0; '
                   f'top: {bar_top}px; display: flex; justify-content: center">'
                   f'<button type="button" aria-label="{name}, 1 left" style="position: relative; width: 72px; '
                   f'height: 56px; box-sizing: border-box; border: 2px solid {c["them_pale"]}; border-radius: 16px; '
                   f'background: {c["card"]}; padding: 0; display: flex; align-items: center; '
                   f'justify-content: center">{icon}<span style="position: absolute; right: -6px; top: -7px; '
                   f'min-width: 22px; height: 22px; border-radius: 11px; background: {c["you"]}; '
                   f'color: {c["paper"]}; font-size: 12px; font-weight: 800; display: flex; align-items: center; '
                   f'justify-content: center">1</span></button></div>')
    return "".join(out)


def firefly(c, s=28):
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" aria-hidden="true" style="display: block">'
            f'<path d="M7 7 h10 v12 q0 2 -2 2 h-6 q-2 0 -2 -2 z M8 4 h8 v3 h-8 z" fill="none" '
            f'stroke="{c["pencil"]}" stroke-width="1.8" stroke-linejoin="round"/>'
            f'<circle cx="12" cy="14" r="2.2" fill="{c["you"]}"/></svg>')


# ---------------------------------------------------------------------------
# The level card
# ---------------------------------------------------------------------------

CARD_STATES = [
    ("6 points, empty", State(6)),
    ("7 points, a pebble", State(7, pebbles=[(0, 3)])),
    ("6 points, half drawn", State(6, you=[(0, 3), (2, 4)], them=[(1, 5), (0, 2)], pebbles=[(3, 5)])),
]


def mini_board(st, mode, size_key, uid, bg, scale=1):
    s = 48 * scale
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 48 48" aria-hidden="true" style="display: block">'
            f'<rect width="48" height="48" fill="{bg}"/>{board(st, mode, size_key, 24, 24, uid)}</svg>')


def card_body(mode, uid):
    c = LOOK[mode]
    out = []
    # The map page behind, dimmed: the path and a few level circles.
    dots = [(96, 690), (180, 646), (270, 600), (200, 520), (110, 470), (120, 380), (220, 330), (280, 250),
            (190, 190), (110, 120)]
    path = "M" + " L".join(f"{x},{y}" for x, y in dots)
    circles = "".join(f'<circle cx="{x}" cy="{y}" r="22" fill="{c["paper"]}" stroke="{c["graphite"]}" '
                      f'stroke-width="2"/>' for x, y in dots)
    out.append(f'<svg width="360" height="800" viewBox="0 0 360 800" aria-hidden="true" style="position: absolute; '
               f'left: 0; top: 0"><path d="{path}" fill="none" stroke="{c["graphite"]}" stroke-width="2" '
               f'stroke-dasharray="2 7" stroke-linecap="round"/>{circles}</svg>')
    out.append('<div style="position: absolute; inset: 0; background: rgba(20,16,12,0.45)"></div>')
    # The card.
    out.append(f'<div role="dialog" aria-label="Level 7" style="position: absolute; left: 0; right: 0; top: 320px; '
               f'bottom: 0; background: {c["card"]}; border-radius: 24px 24px 0 0; box-sizing: border-box; '
               f'padding: 28px 24px 0">')
    out.append(f'<div style="position: absolute; left: 164px; top: 10px; width: 32px; height: 4px; '
               f'border-radius: 2px; background: {c["graphite"]}"></div>')
    out.append(f'<div style="font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">'
               f'Level 7</div>')
    out.append(f'<div style="font-family: Fraunces, serif; font-weight: 600; font-size: 28px; line-height: 36px">'
               f'Mossy Meadow</div>')

    def row(pic_svg, a, b, mt=16):
        return (f'<div style="display: flex; align-items: center; gap: 14px; margin-top: {mt}px">{pic_svg}'
                f'<div><div style="font-weight: 700; font-size: 16px; line-height: 24px">{a}</div>'
                f'<div style="font-weight: 500; font-size: 14px; line-height: 20px; color: {c["graphite"]}">{b}'
                f'</div></div></div>')

    out.append(row(picture("gnome", mode, 48, uid + "g"), "Gnome", "Calm"))
    board_pic = (f'<div role="img" aria-label="The board: 6 points, empty" style="width: 48px; height: 48px">'
                 f'{mini_board(State(6), mode, "card", uid + "b", c["card"])}</div>')
    out.append(row(board_pic, "6 points", "The gnome goes first", 12))
    chip = (f'<div style="width: 48px; height: 48px; box-sizing: border-box; border: 2px solid {c["them_pale"]}; '
            f'border-radius: 14px; display: flex; align-items: center; justify-content: center">'
            f'{scissors(c["pencil"], 26)}</div>')
    out.append(row(chip, "Snip", "Erase one of your own lines", 12))
    stars = [("Win", True), ("Win without a charm", False), ("Win with the danger warning off", False)]
    out.append('<div style="margin-top: 16px; display: flex; flex-direction: column; gap: 4px">')
    for text, got in stars:
        out.append(f'<div style="display: flex; align-items: center; gap: 8px; font-weight: 500; font-size: 14px; '
                   f'line-height: 20px">{star(c["you"], got)}{text}</div>')
    out.append("</div>")
    out.append(f'<button type="button" style="position: absolute; left: 24px; right: 24px; bottom: 24px; '
               f'height: 56px; border: none; border-radius: 28px; background: {c["them"]}; color: {c["paper"]}; '
               f'font-family: inherit; font-weight: 800; font-size: 18px">Play</button>')
    out.append("</div>")
    return "".join(out)


def closeup_svg(mode, uid, w=720):
    """The card's boards at 1 px per dp and four times, without runes (chosen)
    and with D-05's runes (not chosen)."""
    c = LOOK[mode]
    s = [f'<rect width="{w}" height="700" fill="{c["paper"]}"/>']
    y = 0
    for key, what in (("card", "Chosen: stones without runes"), ("card_runes", "Not chosen: D-05's stones with runes")):
        bw, bh = stone_box(SIZES[key])
        head = f"{what}, {bw:.1f} by {bh:.0f} dp"
        y += 40
        s.append(f'<text x="24" y="{y}" font-family="Figtree, sans-serif" font-weight="700" font-size="16" '
                 f'fill="{c["pencil"]}">{head}</text>')
        y += 16
        for k, (label, st) in enumerate(CARD_STATES):
            x = 24 + k * 232
            s.append(f'<g transform="translate({x},{y})"><rect width="48" height="48" fill="{c["card"]}"/>'
                     f'{board(st, mode, key, 24, 24, f"{uid}{key}{k}a")}</g>')
            s.append(f'<g transform="translate({x},{y + 64}) scale(4)"><rect width="48" height="48" '
                     f'fill="{c["card"]}"/>{board(st, mode, key, 24, 24, f"{uid}{key}{k}b")}</g>')
            s.append(f'<text x="{x + 60}" y="{y + 30}" font-family="Figtree, sans-serif" font-weight="500" '
                     f'font-size="14" fill="{c["graphite"]}">{label}</text>')
        y += 64 + 192 + 16
    return s


# ---------------------------------------------------------------------------
# Measurements
# ---------------------------------------------------------------------------


def neighbour(rr, n):
    return 2 * rr * math.sin(math.pi / n)


def stone_box(size):
    """Width and height of a standing stone's outline, over the 7 seeds."""
    ws, hs = [], []
    for i in range(7):
        pts = stones.outline_points("standing", i + 1, size["r"])
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        ws.append(max(xs) - min(xs))
        hs.append(max(ys) - min(ys))
    return max(ws), max(hs)


def measure_rows():
    p, s, k = SIZES["phone"], SIZES["small"], SIZES["card"]
    rows = []

    def r(what, a, b, cc):
        rows.append((what, a, b, cc))

    r("Board disc, across", f"{2 * p['board']} dp", f"{2 * s['board']} dp", "48 dp")
    r("Board to the screen's edge", f"{(360 - 2 * p['board']) // 2} dp", f"{(320 - 2 * s['board']) // 2} dp", "–")
    r("Stones' circle, radius", f"{p['poly']} dp", f"{s['poly']} dp", f"{k['poly']} dp")
    for n in (5, 6, 7):
        r(f"Neighbouring stones, centre to centre, {n} points", f"{neighbour(p['poly'], n):.0f} dp",
          f"{neighbour(s['poly'], n):.0f} dp", f"{neighbour(k['poly'], n):.1f} dp")
    pw, ph = stone_box(p)
    kw, kh = stone_box(k)
    r("Stone, wide by tall (at most)", f"{pw:.0f} by {ph:.0f} dp", f"{pw:.0f} by {ph:.0f} dp",
      f"{kw:.1f} by {kh:.0f} dp")
    r("Stone size r", f"{p['r']} dp", f"{s['r']} dp", f"{k['r']} dp")
    r("Stone outline, Pencil", f"{p['edge']:g} dp", f"{s['edge']:g} dp", f"{k['edge']:g} dp")
    r("Rune, Pencil", "11.4 dp box, 1.6 dp stroke", "11.4 dp box, 1.6 dp stroke", "none")
    r("Halo round a stone, Board colour", f"{p['halo']:g} dp", f"{s['halo']:g} dp", f"{k['halo']:g} dp")
    r("Touch circle round a stone", f"{TOUCH} dp", f"{TOUCH} dp", "–")
    r("Closest touch circles, 7 points: space between", f"{neighbour(p['poly'], 7) - TOUCH:.0f} dp",
      f"{neighbour(s['poly'], 7) - TOUCH:.0f} dp", "–")
    r("Board edge, Pencil", f"{p['frame']:g} dp", f"{s['frame']:g} dp", f"{k['frame']:g} dp")
    r("Dotted guide, Graphite", f"{GUIDE_W:g} dp, dots every 6 dp, {p['guide']} dp inside the edge",
      "the same", "none")
    r("Line (thread), side's ink", f"{p['line']:g} dp, round ends, sag 3.5% of its length", "the same",
      f"{k['line']:g} dp")
    r("Danger line, Ember", f"{p['line']:g} dp, dashes {DANGER_DASH[0]} dp, gaps {DANGER_DASH[1]} dp, flat ends",
      "the same", "not shown")
    r("Fogged line, Graphite", f"two {p['fog']:g} dp strokes, {p['fog_gap']:g} dp apart", "the same",
      f"two {k['fog']:g} dp strokes")
    r("Line being dragged, Graphite", f"{DRAG_W:g} dp, straight, stone to finger", "the same", "–")
    r("Closed triangle: hatch, owner's pale ink", f"{HATCH_W:g} dp every {HATCH_GAP} dp, at 45°", "the same",
      "the same")
    r("Closed triangle: scribble, owner's ink", f"{SCRIBBLE_W:g} dp, rows {SCRIBBLE_ROW} dp apart", "the same",
      "the same")
    r("Closed triangle: crack, Board colour", f"{CRACK_W:g} dp, 7 steps, 5 dp either side", "the same",
      "the same")
    r("Pebble, Graphite", "about 16 by 10 dp, 1.5 dp outline", "the same", "about 6 by 4 dp, 0.8 dp outline")
    r("Pebble's path, Graphite", "1.2 dp, dots every 5 dp", "the same", "0.6 dp, dots every 2.5 dp")
    return rows


AROUND = [
    ("Top row", "48 dp: Pause (48 by 48), the level in Figtree 14/20 bold Graphite, a boss's rounds",
     "the same, 8 dp from the top"),
    ("Opponent's picture, round, Card colour, 1.5 dp Pencil edge", "104 dp", "64 dp"),
    ("Opponent's name", "Figtree 20/28 bold, Moss, centred under the picture", "the same"),
    ("Board's top below the name", "8 dp", "4 dp"),
    ("Player's row below the board", "10 dp: spool and \"You\" in Figtree 20/28 bold Ember; free lines at the right, "
     "the number 20/28 extra bold with tnum", "4 dp, the same row"),
    ("Note under the player's row", "Figtree 16/24 Pencil, one line", "none: no room"),
    ("Turn mark", "a 2.2 dp thread under the name of the side to move, in its ink", "the same"),
    ("Charm button", "72 by 56 dp, 16 dp corners, 2 dp Moss pale edge on Card; 40 dp above the bottom",
     "the same, 24 dp above the bottom"),
    ("Charm count", "22 dp Ember disc, Paper digits, Figtree 12 extra bold", "the same"),
]


def contrast_rows():
    rows = [
        ("Fogged line", "Graphite on board", 3, "graphite", "board"),
        ("Line being dragged", "Graphite on board", 3, "graphite", "board"),
        ("Danger line", "Ember on board", 3, "you", "board"),
        ("Turn mark, name", "Ember on paper", 4.5, "you", "paper"),
        ("Opponent's name", "Moss on paper", 4.5, "them", "paper"),
        ("Free lines, note", "Pencil on paper", 4.5, "pencil", "paper"),
        ("Level, \"free lines\"", "Graphite on paper", 4.5, "graphite", "paper"),
        ("Card text", "Pencil on card", 4.5, "pencil", "card"),
        ("Card secondary text", "Graphite on card", 4.5, "graphite", "card"),
        ("Play button", "Paper on Moss", 4.5, "paper", "them"),
        ("Charm count", "Paper on Ember", 4.5, "paper", "you"),
        ("Charm icon", "Pencil on card", 3, "pencil", "card"),
        ("Charm button edge (quiet; the icon carries it)", "Moss pale on card", None, "them_pale", "card"),
    ]
    out = []
    for what, pair, target, a, b in rows:
        vals = [looks.cut2(looks.contrast(LOOK[m][a], LOOK[m][b])) for m in MODES]
        out.append((what, pair, target, *vals))
    return out


def fog_rows():
    """The fogged line's Graphite against each side's ink, in every view."""
    out = []
    for view in looks.VIEWS:
        row = [view.capitalize()]
        for m in MODES:
            g = looks.simulate(LOOK[m]["graphite"], view)
            for side in ("you", "them"):
                ink = looks.simulate(LOOK[m][side], view)
                row.append(f"{looks.cut2(looks.contrast(g, ink)):.2f} / {looks.delta_e2000(g, ink):.0f}")
        out.append(row)
    return out


def sizes_svg(mode="light"):
    """One 6-point board on a 360 dp phone with its measurements marked."""
    c = LOOK[mode]
    W, H, cx, cy = 360, 360, 180, 180
    p = SIZES["phone"]
    st = State(6, you=[(0, 3)], them=[(1, 4)], danger=False)
    s = [f'<rect width="{W}" height="{H}" fill="{c["paper"]}"/>', board(st, mode, "phone", cx, cy, "sz")]
    pt = [poly_pt(i, 6, cx, cy, p["poly"]) for i in range(6)]
    mark = c["you"]
    # Touch circles.
    for x, y in pt:
        s.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{TOUCH / 2}" fill="none" stroke="{mark}" '
                 f'stroke-width="1" stroke-dasharray="3 3"/>')
    # Board across.
    yb = cy + p["board"] + 14
    s.append(f'<path d="M{cx - p["board"]},{yb} H{cx + p["board"]} M{cx - p["board"]},{yb - 4} v8 '
             f'M{cx + p["board"]},{yb - 4} v8" stroke="{mark}" stroke-width="1"/>')
    s.append(f'<text x="{cx}" y="{yb + 14}" text-anchor="middle" font-family="Figtree, sans-serif" font-size="11" '
             f'font-weight="700" fill="{c["pencil"]}">board {2 * p["board"]} dp</text>')
    # Stones' circle radius.
    s.append(f'<path d="M{cx},{cy} L{pt[0][0]:.1f},{pt[0][1] + 16:.1f}" stroke="{mark}" stroke-width="1"/>')
    s.append(f'<text x="{cx + 6}" y="{cy - 56}" font-family="Figtree, sans-serif" font-size="11" font-weight="700" '
             f'fill="{c["pencil"]}">radius {p["poly"]} dp</text>')
    # Neighbouring stones: a dimension line just inside them.
    (x1, y1), (x2, y2) = pt[4], pt[5]
    s.append(f'<path d="M{x1 + 26:.1f},{y1:.1f} V{y2:.1f} M{x1 + 22:.1f},{y1:.1f} h8 M{x1 + 22:.1f},{y2:.1f} h8" '
             f'stroke="{mark}" stroke-width="1"/>')
    s.append(f'<text x="{x1 + 32:.1f}" y="{(y1 + y2) / 2 + 4:.1f}" font-family="Figtree, sans-serif" '
             f'font-size="11" font-weight="700" fill="{c["pencil"]}">{neighbour(p["poly"], 6):.0f} dp apart</text>')
    s.append(f'<text x="230" y="70" text-anchor="middle" font-family="Figtree, sans-serif" font-size="11" '
             f'font-weight="700" fill="{c["pencil"]}">touch {TOUCH} dp</text>')
    return s


# ---------------------------------------------------------------------------
# Game feel: two directions for the owner to choose between. The layout and
# flow stay the series' (the same parts in the same places); only how each part
# is drawn changes. Both are ink on paper, the series' medium.
#   stone: Rune stones. Buttons, frames and goals are stones drawn in ink, with
#          a hatched foot for depth.
#   tag:   Thread and tags. Cards are kraft tags on thread, buttons are patches
#          sewn on, the world's name is on a ribbon.
# ---------------------------------------------------------------------------

FEEL = {
    "stone": "A. Rune stones",
    "tag": "B. Thread and tags",
}
FOOT = 5  # depth of a button's hatched foot; a press sinks the button onto it


def wob_points(x, y, w, h, r, seed, amp):
    """Points round a rounded rectangle, each nudged a little, so the outline
    looks drawn by hand. The same seed gives the same outline."""
    rnd = stones.Rand(seed)
    pts = []
    corners = [(x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)]
    for k, (cx, cy, a0) in enumerate(corners):
        for j in range(3):
            a = math.radians(a0 + 45 * j)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
        # Points along the side that follows this corner.
        nx, ny, _ = corners[(k + 1) % 4]
        ex, ey = cx + r * math.cos(math.radians(a0 + 90)), cy + r * math.sin(math.radians(a0 + 90))
        sx, sy = nx + r * math.cos(math.radians(a0 + 90)), ny + r * math.sin(math.radians(a0 + 90))
        steps = max(1, int(math.hypot(sx - ex, sy - ey) // 48))
        for j in range(1, steps + 1):
            t = j / (steps + 1)
            pts.append((ex + (sx - ex) * t, ey + (sy - ey) * t))
    return [(px + amp * (2 * rnd.next() - 1), py + amp * (2 * rnd.next() - 1)) for px, py in pts]


def wob(x, y, w, h, r, seed, amp=1.2):
    return stones.smooth_path(wob_points(x, y, w, h, r, seed, amp))


def hatch_fill(uid, d, c, color=None, gap=3.2, width=0.9):
    """Hatching clipped to a path: the pen's way of shading."""
    color = color or c["graphite"]
    xs = [float(v) for v in d.replace("M", " ").replace("C", " ").replace("Z", " ").replace(",", " ").split()]
    px, py = xs[0::2], xs[1::2]
    x0, x1, y0, y1 = min(px), max(px), min(py), max(py)
    lines, k = [], x0 - (y1 - y0)
    while k < x1:
        lines.append(f"M{k:.1f},{y1:.1f} L{k + (y1 - y0):.1f},{y0:.1f}")
        k += gap
    return (f'<clipPath id="hf{uid}"><path d="{d}"/></clipPath>'
            f'<path d="{" ".join(lines)}" stroke="{color}" stroke-width="{width}" clip-path="url(#hf{uid})"/>')


def slab(w, h, fill, c, uid, seed, r=14, foot=FOOT, edge=None):
    """A button as a flat stone slab on its hatched foot."""
    edge = edge or c["pencil"]
    top = wob(2, 2, w - 4, h - 4 - foot, r, seed)
    base = wob(2, 2 + foot, w - 4, h - 4 - foot, r, seed)
    return (f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" aria-hidden="true" '
            f'style="position: absolute; left: 0; top: 0; overflow: visible">'
            f'<path d="{base}" fill="{c["board"]}"/>{hatch_fill(uid, base, c)}'
            f'<path d="{base}" fill="none" stroke="{edge}" stroke-width="2" stroke-linejoin="round"/>'
            f'<path d="{top}" fill="{fill}" stroke="{edge}" stroke-width="2" stroke-linejoin="round"/></svg>')


def patch(w, h, fill, stitch, c, uid, seed, r=12, foot=4):
    """A button as a cloth patch sewn on: a running stitch just inside its edge,
    and a shadow where it stands off the paper."""
    top = wob(2, 2, w - 4, h - 4 - foot, r, seed, 0.8)
    base = wob(2, 2 + foot, w - 4, h - 4 - foot, r, seed, 0.8)
    inner = wob(8, 8, w - 16, h - 16 - foot, max(2, r - 6), seed, 0.8)
    return (f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" aria-hidden="true" '
            f'style="position: absolute; left: 0; top: 0; overflow: visible">'
            f'<path d="{base}" fill="{c["pencil"]}" fill-opacity="0.35"/>'
            f'<path d="{top}" fill="{fill}" stroke="{c["pencil"]}" stroke-width="1.5" stroke-linejoin="round"/>'
            f'<path d="{inner}" fill="none" stroke="{stitch}" stroke-width="1.6" stroke-dasharray="6 4" '
            f'stroke-linecap="round"/></svg>')


def tag_shape(w, h, cut=14):
    """A luggage tag: corners cut at the top, a punched hole."""
    return (f"M{cut},1 L{w - cut},1 L{w - 1},{cut} L{w - 1},{h - 6} Q{w - 1},{h - 1} {w - 6},{h - 1} "
            f"L6,{h - 1} Q1,{h - 1} 1,{h - 6} L1,{cut} Z")


def tag_svg(w, h, c, fill=None, thread_up=16):
    fill = fill or c["board"]
    return (f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" aria-hidden="true" '
            f'style="position: absolute; left: 0; top: 0; overflow: visible">'
            f'<path d="M{w / 2},9 Q{w / 2 - 6},{-thread_up / 2} {w / 2 + 4},{-thread_up}" fill="none" '
            f'stroke="{c["you"]}" stroke-width="1.6" stroke-linecap="round"/>'
            f'<path d="{tag_shape(w, h)}" fill="{fill}" stroke="{c["pencil"]}" stroke-width="1.5" '
            f'stroke-linejoin="round"/>'
            f'<circle cx="{w / 2}" cy="10" r="4" fill="{c["paper"]}" stroke="{c["pencil"]}" stroke-width="1.5"/>'
            f'<path d="{tag_shape(w - 10, h - 10, 10)}" transform="translate(5,5)" fill="none" '
            f'stroke="{c["graphite"]}" stroke-width="1" stroke-dasharray="4 3"/></svg>')


def standing_stone_svg(d, fill, edge, mark, mark_color, seed, uid, w=1.6):
    """A small standing stone carrying a mark: a goal, the pause button."""
    pts = stones.outline_points("standing", seed, d / 2.3)
    path = stones.smooth_path(pts, d / 2, d / 2 + 1)
    return (f'<svg width="{d}" height="{d}" viewBox="0 0 {d} {d}" aria-hidden="true" style="display: block">'
            f'<path d="{path}" fill="{fill}" stroke="{edge}" stroke-width="{w}" stroke-linejoin="round"/>'
            f'<g transform="translate({d / 2},{d / 2 + 2}) scale({d / 40:.3f})">{mark(mark_color)}</g></svg>')


def star_mark(color, filled=True):
    f = color if filled else "none"
    return (f'<path d="M0,-9 L2.6,-2.8 L9.2,-2.6 L4,1.6 L5.8,8 L0,4.3 L-5.8,8 L-4,1.6 L-9.2,-2.6 L-2.6,-2.8 Z" '
            f'fill="{f}" stroke="{color}" stroke-width="1.6" stroke-linejoin="round"/>')


def pause_mark(color):
    return f'<path d="M-3.5,-7 V7 M3.5,-7 V7" stroke="{color}" stroke-width="2.6" stroke-linecap="round"/>'


def stitched_star(color, filled, fill, s=34):
    pts = []
    for k in range(10):
        a = math.radians(-90 + 36 * k)
        rr = 15 if k % 2 == 0 else 6.6
        pts.append(f"{17 + rr * math.cos(a):.1f},{18 + rr * math.sin(a):.1f}")
    d = "M" + " L".join(pts) + " Z"
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 34 34" aria-hidden="true" style="display: block">'
            f'<path d="{d}" fill="{fill if filled else "none"}" stroke="{color}" stroke-width="1.6" '
            f'stroke-dasharray="{"none" if filled else "3 2.5"}" stroke-linejoin="round"/></svg>')


def ribbon(w, text, c):
    """The world's name on a ribbon with forked tails."""
    h, t = 40, 22
    x0, x1 = t, w - t
    body = f"M{x0},6 Q{w / 2},0 {x1},6 L{x1},{h + 2} Q{w / 2},{h - 4} {x0},{h + 2} Z"
    lt = f"M{x0 + 6},14 L1,14 L10,{14 + (h - 4) / 2} L1,{h + 10} L{x0 + 6},{h + 10} Z"
    rt = f"M{x1 - 6},14 L{w - 1},14 L{w - 10},{14 + (h - 4) / 2} L{w - 1},{h + 10} L{x1 - 6},{h + 10} Z"
    return (f'<div style="position: relative; width: {w}px; height: {h + 12}px">'
            f'<svg width="{w}" height="{h + 12}" viewBox="0 0 {w} {h + 12}" aria-hidden="true" '
            f'style="position: absolute; left: 0; top: 0">'
            f'<path d="{lt}" fill="{c["you_pale"]}" stroke="{c["pencil"]}" stroke-width="1.5" stroke-linejoin="round"/>'
            f'<path d="{rt}" fill="{c["you_pale"]}" stroke="{c["pencil"]}" stroke-width="1.5" stroke-linejoin="round"/>'
            f'<path d="{body}" fill="{c["you"]}" stroke="{c["pencil"]}" stroke-width="1.5" stroke-linejoin="round"/>'
            f'<path d="M{x0 + 6},9 Q{w / 2},3.5 {x1 - 6},9" fill="none" stroke="{c["you_pale"]}" '
            f'stroke-width="1.2" stroke-dasharray="4 3"/></svg>'
            f'<div style="position: absolute; left: {x0}px; right: {t}px; top: 7px; text-align: center; '
            f'font-family: Fraunces, serif; font-weight: 600; font-size: 22px; line-height: 30px; '
            f'color: {c["paper"]}">{text}</div></div>')


def pips(n, of, c, style):
    """The computer's strength as marks: small stones or knots, filled up to n."""
    out = []
    for k in range(of):
        on = k < n
        if style == "stone":
            out.append(standing_stone_svg(14, c["them"] if on else c["board"], c["pencil"] if on else c["graphite"],
                                          lambda col: "", c["paper"], 3 + k, f"pip{k}", 1.2))
        else:
            out.append(f'<svg width="12" height="12" viewBox="0 0 12 12" aria-hidden="true" style="display: block">'
                       f'<circle cx="6" cy="6" r="4.5" fill="{c["them"] if on else "none"}" stroke="{c["them"]}" '
                       f'stroke-width="1.4"/></svg>')
    return f'<span style="display: inline-flex; align-items: center; gap: 2px">{"".join(out)}</span>'


def feel_card_body(mode, style, uid):
    c = LOOK[mode]
    out = []
    # The map page behind, dimmed, as on the plain card.
    dots = [(96, 690), (180, 646), (270, 600), (200, 520), (110, 470), (120, 380), (220, 330), (280, 250),
            (190, 190), (110, 120)]
    path = "M" + " L".join(f"{x},{y}" for x, y in dots)
    circles = "".join(f'<circle cx="{x}" cy="{y}" r="22" fill="{c["paper"]}" stroke="{c["graphite"]}" '
                      f'stroke-width="2"/>' for x, y in dots)
    out.append(f'<svg width="360" height="800" viewBox="0 0 360 800" aria-hidden="true" style="position: absolute; '
               f'left: 0; top: 0"><path d="{path}" fill="none" stroke="{c["graphite"]}" stroke-width="2" '
               f'stroke-dasharray="2 7" stroke-linecap="round"/>{circles}</svg>')
    out.append('<div style="position: absolute; inset: 0; background: rgba(20,16,12,0.45)"></div>')
    top = 268
    # The card itself: a stone slab, or a kraft tag hung on thread.
    if style == "stone":
        d = wob(10, top, 340, 560, 30, 41, 2.2)
        sheet = (f'<path d="{d}" fill="{c["card"]}" stroke="{c["pencil"]}" stroke-width="2" stroke-linejoin="round"/>'
                 f'<path d="{wob(18, top + 8, 324, 560, 24, 41, 2.2)}" fill="none" stroke="{c["graphite"]}" '
                 f'stroke-width="0.8" stroke-dasharray="1 5" stroke-linecap="round"/>')
    else:
        d = (f"M40,{top} L320,{top} L350,{top + 30} L350,{top + 560} L10,{top + 560} L10,{top + 30} Z")
        sheet = (f'<path d="M180,{top + 14} Q170,{top - 40} 186,{top - 90}" fill="none" stroke="{c["you"]}" '
                 f'stroke-width="2" stroke-linecap="round"/>'
                 f'<path d="{d}" fill="{c["card"]}" stroke="{c["pencil"]}" stroke-width="2" stroke-linejoin="round"/>'
                 f'<path d="M44,{top + 8} L316,{top + 8} L342,{top + 34} L342,{top + 560} L18,{top + 560} '
                 f'L18,{top + 34} Z" fill="none" stroke="{c["graphite"]}" stroke-width="1.2" stroke-dasharray="6 4"/>'
                 f'<circle cx="180" cy="{top + 16}" r="6" fill="{c["paper"]}" stroke="{c["pencil"]}" stroke-width="1.5"/>')
    out.append(f'<svg width="360" height="800" viewBox="0 0 360 800" aria-hidden="true" style="position: absolute; '
               f'left: 0; top: 0; overflow: visible">{sheet}</svg>')
    # Close: a way back that is always in the same corner.
    close_d = (standing_stone_svg(40, c["board"], c["pencil"], lambda col: (
        f'<path d="M-5,-5 L5,5 M5,-5 L-5,5" stroke="{col}" stroke-width="2.4" stroke-linecap="round"/>'),
        c["pencil"], 5, "x") if style == "stone" else
        f'<svg width="40" height="40" viewBox="0 0 40 40" aria-hidden="true" style="display: block">'
        f'<circle cx="20" cy="20" r="16" fill="{c["board"]}" stroke="{c["pencil"]}" stroke-width="1.5"/>'
        f'<circle cx="20" cy="20" r="12" fill="none" stroke="{c["graphite"]}" stroke-width="1" '
        f'stroke-dasharray="3 2.5"/><path d="M15,15 L25,25 M25,15 L15,25" stroke="{c["pencil"]}" '
        f'stroke-width="2.2" stroke-linecap="round"/></svg>')
    out.append(f'<button type="button" aria-label="Close" style="position: absolute; right: 22px; top: {top + 12}px; '
               f'width: 48px; height: 48px; border: none; background: transparent; padding: 0; display: flex; '
               f'align-items: center; justify-content: center">{close_d}</button>')
    # Heading.
    head_top = top + 30
    if style == "stone":
        out.append(f'<div style="position: absolute; left: 36px; top: {head_top}px">'
                   f'<div style="font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">'
                   f'World 1 · Level 7</div>'
                   f'<div style="position: relative; font-family: Fraunces, serif; font-weight: 600; font-size: 30px; '
                   f'line-height: 38px">Mossy Meadow'
                   f'{underline(c["them"], 196)}</div></div>')
    else:
        out.append(f'<div style="position: absolute; left: 0; right: 0; top: {head_top + 2}px; text-align: center; '
                   f'font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">World 1 · Level 7</div>')
        out.append(f'<div style="position: absolute; left: 50px; top: {head_top + 24}px">'
                   f'{ribbon(260, "Mossy Meadow", c)}</div>')
    # The three parts of the level as equal tiles: who you play, the board, your charm.
    tiles_top = top + (112 if style == "stone" else 126)
    tw, th = 96, 124

    def tile(k, art, name, sub, label):
        x = 24 + k * (tw + 12)
        if style == "stone":
            bg = (f'<svg width="{tw}" height="{th}" viewBox="0 0 {tw} {th}" aria-hidden="true" '
                  f'style="position: absolute; left: 0; top: 0; overflow: visible">'
                  f'<path d="{wob(1, 1, tw - 2, th - 2, 16, 60 + k, 1.4)}" fill="{c["board"]}" stroke="{c["pencil"]}" '
                  f'stroke-width="1.5" stroke-linejoin="round"/></svg>')
        else:
            bg = tag_svg(tw, th, c, thread_up=8)
        return (f'<div role="group" aria-label="{label}" style="position: absolute; left: {x}px; top: {tiles_top}px; '
                f'width: {tw}px; height: {th}px">{bg}'
                f'<div style="position: absolute; left: 0; right: 0; top: {22 if style == "tag" else 12}px; '
                f'display: flex; flex-direction: column; align-items: center; gap: 4px">{art}'
                f'<div style="font-weight: 800; font-size: 14px; line-height: 18px; margin-top: 2px">{name}</div>'
                f'<div style="font-weight: 500; font-size: 12px; line-height: 16px; color: {c["graphite"]}; '
                f'display: flex; align-items: center; gap: 4px">{sub}</div></div></div>')

    board_art = f'<div style="width: 48px; height: 48px">{mini_board(State(6), mode, "card", uid + "b", c["board"])}</div>'
    charm_art = f'<div style="width: 48px; height: 48px; display: flex; align-items: center; justify-content: center">{scissors(c["pencil"], 32)}</div>'
    out.append(tile(0, picture("gnome", mode, 48, uid + "g"), "Gnome", "Calm " + pips(2, 3, c, style),
                    "Gnome, calm: strength 2 of 3"))
    out.append(tile(1, board_art, "6 points", "Gnome first", "The board: 6 points, the gnome goes first"))
    out.append(tile(2, charm_art, "Snip", "Your charm", "Your charm: Snip, erase one of your own lines"))
    # Goals: the three stars as objects in a row, each with its few words.
    goals_top = tiles_top + th + 52
    out.append(f'<div style="position: absolute; left: 0; right: 0; top: {goals_top - 30}px; text-align: center; '
               f'font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">Stars</div>')
    goals = [("Win", True), ("No charm", False), ("Warning off", False)]
    cells = []
    for k, (text, got) in enumerate(goals):
        if style == "stone":
            art = standing_stone_svg(44, c["you"] if got else c["board"], c["pencil"] if got else c["graphite"],
                                     lambda col, g=got: star_mark(col, True), c["paper"] if got else c["graphite"],
                                     8 + k, f"g{k}", 1.8)
        else:
            art = stitched_star(c["you"] if got else c["graphite"], got, c["you"], 40)
        cells.append(f'<div style="display: flex; flex-direction: column; align-items: center; gap: 2px; width: 96px">'
                     f'{art}<div style="font-weight: 600; font-size: 13px; line-height: 18px; '
                     f'color: {c["pencil"] if got else c["graphite"]}">{text}</div></div>')
    out.append(f'<div role="list" aria-label="Stars: 1 of 3. Win, done. Win without a charm. Win with the danger '
               f'warning off." style="position: absolute; left: 24px; right: 24px; top: {goals_top}px; display: flex; '
               f'justify-content: space-between">{"".join(cells)}</div>')
    # Play.
    bw, bh = 248, 68
    art = slab(bw, bh, c["them"], c, uid + "play", 77, 16) if style == "stone" else \
        patch(bw, bh, c["them"], c["them_pale"], c, uid + "play", 77, 14)
    foot = FOOT if style == "stone" else 4
    out.append(f'<button type="button" style="position: absolute; left: {(360 - bw) / 2}px; top: 696px; width: {bw}px; '
               f'height: {bh}px; border: none; background: transparent; padding: 0 0 {foot}px; font-family: inherit">'
               f'{art}<span style="position: relative; display: block; font-weight: 800; font-size: 22px; '
               f'line-height: {bh - foot}px; letter-spacing: 0.02em; color: {c["paper"]}">Play</span></button>')
    return "".join(out)


def feel_game_body(f, mode, style, uid):
    """The game screen with the same parts in the same places as the plain
    frames, drawn in one direction."""
    c = LOOK[mode]
    st = f["state"]
    W, H = 360, 800
    out = []
    pause = (standing_stone_svg(40, c["board"], c["pencil"], pause_mark, c["pencil"], 11, "p") if style == "stone"
             else f'<svg width="40" height="40" viewBox="0 0 40 40" aria-hidden="true" style="display: block">'
                  f'<circle cx="20" cy="20" r="16" fill="{c["board"]}" stroke="{c["pencil"]}" stroke-width="1.5"/>'
                  f'<circle cx="20" cy="20" r="12" fill="none" stroke="{c["graphite"]}" stroke-width="1" '
                  f'stroke-dasharray="3 2.5"/><g transform="translate(20,20)">{pause_mark(c["pencil"])}</g></svg>')
    out.append(f'<button type="button" aria-label="Pause" style="position: absolute; left: 8px; top: 24px; width: 48px; '
               f'height: 48px; border: none; background: transparent; padding: 0; display: flex; align-items: center; '
               f'justify-content: center">{pause}</button>')
    out.append(f'<div style="position: absolute; left: 60px; right: 60px; top: 38px; text-align: center; '
               f'font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">{f["label"]}</div>')
    # The opponent's picture, in a stone ring or a stitched hoop.
    pic, pic_top = 104, 76
    if style == "stone":
        ring = (f'<path d="{wob(2, 2, pic + 12, pic + 12, (pic + 12) / 2 - 1, 91, 1.6)}" fill="none" '
                f'stroke="{c["pencil"]}" stroke-width="2.5"/>')
    else:
        ring = (f'<circle cx="{(pic + 16) / 2}" cy="{(pic + 16) / 2}" r="{pic / 2 + 5}" fill="none" '
                f'stroke="{c["you"]}" stroke-width="1.6" stroke-dasharray="5 4"/>')
    out.append(f'<div style="position: absolute; left: {(W - pic) / 2}px; top: {pic_top}px">'
               f'{picture(f["opp"], mode, pic, uid)}</div>'
               f'<svg width="{pic + 16}" height="{pic + 16}" viewBox="0 0 {pic + 16} {pic + 16}" aria-hidden="true" '
               f'style="position: absolute; left: {(W - pic) / 2 - 8}px; top: {pic_top - 8}px">{ring}</svg>')
    name_top = pic_top + pic + 8
    out.append(f'<div style="position: absolute; left: 0; right: 0; top: {name_top}px; text-align: center">'
               f'<span style="font-weight: 700; font-size: 20px; line-height: 28px; color: {c["them"]}">'
               f'{f["name"]}</span></div>')
    bh = 2 * SIZES["phone"]["board"] + 8
    board_top = name_top + 36
    out.append(f'<div style="position: absolute; left: 0; top: {board_top}px"><svg width="{W}" height="{bh}" '
               f'viewBox="0 0 {W} {bh}" role="img" aria-label="{html.escape(board_label(st))}" '
               f'style="display: block; overflow: visible">{board(st, mode, "phone", W / 2, bh / 2, uid)}</svg></div>')
    you_top = board_top + bh + 10
    ul = underline(c["you"], 44) if f["turn"] == "you" else ""
    out.append(f'<div style="position: absolute; left: 16px; right: 16px; top: {you_top}px; display: flex; '
               f'align-items: center; justify-content: space-between">'
               f'<div style="display: flex; align-items: center; gap: 8px">{spool(c)}'
               f'<span style="position: relative; font-weight: 700; font-size: 20px; line-height: 28px; '
               f'color: {c["you"]}">You{ul}</span></div>'
               f'<div style="display: flex; align-items: baseline; gap: 6px">'
               f'<span style="font-weight: 800; font-size: 20px; line-height: 28px; font-feature-settings: \'tnum\'">'
               f'{len(st.free)}</span><span style="font-weight: 700; font-size: 14px; line-height: 20px; '
               f'color: {c["graphite"]}">free lines</span></div></div>')
    out.append(f'<div style="position: absolute; left: 24px; right: 24px; top: {you_top + 44}px; text-align: center; '
               f'font-weight: 500; font-size: 16px; line-height: 24px">{html.escape(f["note"])}</div>')
    # The charm: a stone slab or a tag, its count an ember pebble or knot.
    cw, ch = 76, 64
    art = slab(cw, ch, c["card"], c, uid + "ch", 13, 14) if style == "stone" else tag_svg(cw, ch - 4, c, c["card"], 10)
    count = (f'<span style="position: absolute; right: -8px; top: -8px; min-width: 24px; height: 22px; '
             f'border-radius: 12px 10px 12px 9px; background: {c["you"]}; border: 1.5px solid {c["pencil"]}; '
             f'color: {c["paper"]}; font-size: 12px; font-weight: 800; display: flex; align-items: center; '
             f'justify-content: center; box-sizing: border-box">1</span>')
    out.append(f'<div role="toolbar" aria-label="Charms" style="position: absolute; left: 0; right: 0; top: {H - 40 - ch}px; '
               f'display: flex; justify-content: center"><button type="button" aria-label="Snip, 1 left" '
               f'style="position: relative; width: {cw}px; height: {ch}px; border: none; background: transparent; '
               f'padding: 0 0 {FOOT if style == "stone" else 0}px">{art}'
               f'<span style="position: relative; display: flex; align-items: center; justify-content: center; '
               f'height: 100%; padding-top: {6 if style == "tag" else 0}px; box-sizing: border-box">'
               f'{scissors(c["pencil"])}</span>{count}</button></div>')
    return "".join(out)


FEEL_REVIEW = """Game feel, for you to choose (A or B, or parts of each):

Research: a screen reads as an app when every part is the platform's default (a bottom sheet with a drag handle, a list of rows, stars as bullets, a flat pill button). It reads as a game when its parts are objects from the game's world, its goals are shown as things to win, and its buttons have depth and press down.

The series shares the layout and flow: the same parts in the same places, so a Pinfold player finds their way. What Sixth Stone owns is how each part is drawn. Neither direction uses Pinfold's notebook, tape or sticky notes.

A. Rune stones: the card is a stone slab; Play is a moss slab standing on a hatched foot that it sinks onto when pressed; goals are three small standing stones that turn ember when won; the computer's strength is three small stones.

B. Thread and tags: the card is a kraft tag hung on ember thread; the world's name is on a ribbon; the three parts are luggage tags; Play is a cloth patch sewn on; goals are stitched stars.

Kept in both: one clear Play button, the largest thing on the card; a close button always top right; every part labelled in words; touch targets of 48 dp or more; the same contrast targets.

My pick: A. Stones are the game's name and its board, so they tie every screen to the game. B is warmer, but tags and ribbons are common in casual games, and paper crafts sit closer to Pinfold's taped notebook."""


# ---------------------------------------------------------------------------
# Files
# ---------------------------------------------------------------------------


def svg(w, h, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w:.0f}" height="{h:.0f}" '
            f'viewBox="0 0 {w:.0f} {h:.0f}">\n' + "\n".join(body) + "\n</svg>\n")


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(text)


def write_repo_images():
    # Every state's board, light above dark, as on a 360 dp phone.
    cell, gap = 320, 16
    n = len(GAME_FRAMES)
    body = []
    for row, mode in enumerate(MODES):
        c = LOOK[mode]
        for k, f in enumerate(GAME_FRAMES):
            ox, oy = k * (cell + gap), row * (cell + 30 + gap)
            body.append(f'<g transform="translate({ox},{oy})"><rect width="{cell}" height="{cell + 30}" '
                        f'fill="{c["paper"]}"/>')
            body.append(board(f["state"], mode, "phone", cell / 2, cell / 2 + 2, f"r{f['id']}{mode}"))
            body.append(f'<text x="{cell / 2}" y="{cell + 20}" text-anchor="middle" font-family="sans-serif" '
                        f'font-size="13" fill="{c["pencil"]}">{html.escape(f["title"])}</text></g>')
    write(os.path.join(HERE, "boards.svg"), svg(n * (cell + gap) - gap, 2 * (cell + 30) + gap, body))
    # The card's boards.
    body = []
    for row, mode in enumerate(MODES):
        body.append(f'<g transform="translate(0,{row * 716})">')
        body += closeup_svg(mode, f"c{mode}")
        body.append("</g>")
    write(os.path.join(HERE, "card.svg"), svg(720, 716 + 700, body))
    write(os.path.join(HERE, "sizes.svg"), svg(360, 360, sizes_svg()))


def table_html(head, rows, c, widths):
    th = "".join(f'<th style="text-align: left; padding: 6px 8px; width: {w}; font-weight: 700; '
                 f'border-bottom: 1.5px solid {c["pencil"]}">{h}</th>' for h, w in zip(head, widths))
    trs = []
    for r in rows:
        tds = "".join(f'<td style="padding: 6px 8px; vertical-align: top; border-bottom: 1px solid {c["them_pale"]}">'
                      f'{html.escape(str(v))}</td>' for v in r)
        trs.append(f"<tr>{tds}</tr>")
    return (f'<table style="width: 100%; border-collapse: collapse; font-size: 13px; line-height: 18px; '
            f'font-feature-settings: \'tnum\'"><thead><tr>{th}</tr></thead><tbody>{"".join(trs)}</tbody></table>')


def measurements_body(mode):
    c = LOOK[mode]
    out = [f'<div style="padding: 40px; box-sizing: border-box">',
           f'<h1 style="margin: 0; font-family: Fraunces, serif; font-weight: 600; font-size: 36px; line-height: 44px">'
           f'Measurements for A-01</h1>',
           f'<p style="margin: 8px 0 24px; font-size: 16px; line-height: 24px; color: {c["graphite"]}">'
           f'Everything in dp, drawn at 1 px per dp. Colours by their names in decision 0003. The same numbers are '
           f'in docs/design/board.md.</p>',
           f'<div style="display: flex; gap: 32px; align-items: flex-start">',
           f'<svg width="360" height="360" viewBox="0 0 360 360" role="img" aria-label="A 6-point board with its '
           f'measurements marked" style="display: block; flex: none">{"".join(sizes_svg(mode))}</svg>',
           f'<div style="font-size: 14px; line-height: 20px">'
           f'<p style="margin: 0 0 12px"><b>Drawing order:</b> board, edge and guide, hatching, pebble paths, '
           f'fogged lines, the opponent\'s lines, the player\'s lines, danger lines, scribble and crack, the line '
           f'being dragged, pebbles, stones (halo, fill, outline, rune).</p>'
           f'<p style="margin: 0 0 12px"><b>Lines run centre to centre.</b> Each stone\'s halo covers their ends, '
           f'so a line never touches a stone.</p>'
           f'<p style="margin: 0"><b>Picking a line:</b> drag from stone to stone, or tap two stones. A touch '
           f'inside a stone\'s 72 dp circle picks it. On the smallest board, 7 points on a 320 dp phone, the '
           f'circles stay 19 dp apart.</p></div></div>',
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">The board and its pieces</h2>',
           table_html(["", "360 dp phone", "320 dp phone", "48 dp level card"], measure_rows(), c,
                      ["34%", "26%", "20%", "20%"]),
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">Around the board</h2>',
           table_html(["", "360 dp phone", "320 dp phone"], AROUND, c, ["30%", "45%", "25%"]),
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">Contrast of the new pairs</h2>',
           table_html(["What", "Pair", "Target", "Light", "Dark"],
                      [(w, p, "–" if t is None else f"{t:g}", f"{lt:.2f}", f"{dk:.2f}")
                       for w, p, t, lt, dk in contrast_rows()], c, ["34%", "30%", "12%", "12%", "12%"]),
           "</div>"]
    return "".join(out)


README = [
    ("What this is", "D-01: Sixth Stone's board and pieces in the Moss and Ember look (decision 0003), with "
     "D-05's standing stones. Light frames on the first row, the same frames dark below. Measurements for A-01 "
     "are on the tall sheet at the right end."),
    ("The frames", "An empty board on 5, 6 and 7 points; a game in play, the player dragging a line; danger "
     "lines; a closed triangle, the gnome's and the player's (cracked, scribbled, hatched); fogged lines with a "
     "boss across the board (Bog Wisp, World 2); a pebble on a path; the same game in play on a 320 dp phone; "
     "the level card with the board at 48 dp, and that board close up."),
    ("What is the subject", "The round board and everything on it. The frame around it (top row, the "
     "opponent's place, the player's row, the charm bar, the level card) comes from the series' core board view "
     "and screens; it is drawn here only to place the board and check that it fits."),
    ("Stand-ins", "The gnome and Bog Wisp are drawn in code to hold their place, and in the dark frames they keep "
     "a light disc. The real pictures, and their dark versions, come from the picture sheets (illustrations.md) "
     "after the design gate, D-04."),
    ("Every position is real", "Each board is checked by the script that draws it: only the closed triangle "
     "shown is closed, and the danger lines are exactly the free lines that would close one of the player's "
     "triangles."),
    ("Game feel", "Below the frames: two directions for how the parts around the board are drawn, A. Rune "
     "stones and B. Thread and tags, each as the level card and a game in play. The layout stays the series'; "
     "only how each part is drawn changes. The yellow note beside them sums up the research and the choice."),
    ("Redrawing", "python3 docs/design/board/draw.py --canvas <folder> writes every frame of this canvas. The "
     "numbers and drawing rules are on docs/design/board.md."),
]


def readme_body():
    c = LOOK["light"]
    out = [f'<div style="padding: 48px; box-sizing: border-box">',
           f'<h1 style="margin: 0; font-family: Fraunces, serif; font-weight: 600; font-size: 44px; '
           f'line-height: 52px">Sixth Stone canvas</h1>',
           f'<p style="margin: 8px 0 32px; font-size: 18px; line-height: 28px; color: {c["graphite"]}">'
           f'The board, its pieces and the look, light and dark.</p>']
    for head, text in README:
        out.append(f'<h2 style="margin: 0 0 6px; font-size: 18px; line-height: 26px">{head}</h2>'
                   f'<p style="margin: 0 0 24px; font-size: 16px; line-height: 24px">{html.escape(text)}</p>')
    out.append("</div>")
    return "".join(out)


REVIEW = """D-01 Board, pieces and the look, for review:

1. The duel: the opponent's round picture above the board, the player's row below. The board is 300 dp across on a 360 dp phone, 266 dp on a 320 dp one; stones keep their size.

2. Turn: a short thread in the side's ink under the name of whoever moves. A note under the player's row says what happens, in one line; the small phone has no room for it.

3. Danger lines show on the player's turn, all of them at once, dashed in Ember with flat ends: 8 dp dashes, 6 dp gaps.

4. A fogged line is a thin double pencil stroke in Graphite. Its colour alone sits too close to the inks (1.22:1 against Ember on light paper), so its shape tells it apart.

5. A closed triangle: hatched in its owner's pale ink, scribbled over in its ink, cracked in the Board colour.

6. The level card keeps the board's shape but drops the runes: at 48 dp they turn to specks and the stones cover the lines. Close up on the frame after the card.

7. Touch: a 72 dp circle round each stone. On the smallest board (7 points, 320 dp) the circles stay 19 dp apart.

8. The gnome and Bog Wisp are stand-ins until the picture sheets."""


def write_canvas(root):
    proj = os.path.join(root, "project")
    boards, order, notes = {}, [], {}
    files = {}
    x0, gap, row_y = 800, 80, {"light": 0, "dark": 1180}

    def add(name, title, x, y, w, h, body, mode):
        path = f"{name}.dc.html"
        files[path] = frame_html(title, body, w, h, mode)
        boards[path] = {"x": x, "y": y, "w": w, "h": h, "title": title}
        order.append(path)

    files["Main.dc.html"] = None
    boards["Main.dc.html"] = {"x": 0, "y": 0, "w": 720, "h": 1160, "title": "Read me"}
    order.append("Main.dc.html")
    x_end = x0
    for mode in MODES:
        sfx, word = ("", "light") if mode == "light" else ("Dark", "dark")
        x, y = x0, row_y[mode]
        for f in GAME_FRAMES:
            uid = f"{f['id']}{mode}"
            add(f["id"] + sfx, f"{f['title']}, {word}", x, y, 360, 800,
                game_body(f, mode, PHONE, uid), mode)
            x += 360 + gap
        play = next(f for f in GAME_FRAMES if f["id"] == "Play")
        add("SmallPlay" + sfx, f"The game in play on a 320 dp phone, {word}", x, y, 320, 568,
            game_body(play, mode, SMALL, f"small{mode}"), mode)
        x += 320 + gap
        add("LevelCard" + sfx, f"The level card, the board at 48 dp, {word}", x, y, 360, 800, card_body(mode, f"lc{mode}"),
            mode)
        x += 360 + gap
        cu = "".join(closeup_svg(mode, f"cu{mode}"))
        add("CardBoard" + sfx, f"The level card's board, close up, {word}", x, y, 720, 700,
            f'<svg width="720" height="700" viewBox="0 0 720 700" role="img" aria-label="The level card\'s board at '
            f'1 px per dp and four times, without runes and with them" style="display: block">{cu}</svg>', mode)
        x += 720 + gap
        x_end = x
    add("Measurements", "Measurements for A-01", x_end, 0, 760, MEASURE_H, measurements_body("light"), "light")
    notes["rowLight"] = {"x": x0, "y": -260, "kind": "title1", "maxW": x_end - gap - x0,
                         "text": "Light: empty boards, a game in play, danger, closed triangles, fog, a pebble, "
                                 "the small phone and the level card"}
    notes["rowDark"] = {"x": x0, "y": 920, "kind": "title1", "maxW": x_end - gap - x0,
                        "text": "Dark: the same frames"}
    notes["d01"] = {"x": x_end + 760 + gap, "y": 0, "w": 420, "fill": "orange", "text": REVIEW}
    # Game feel: the two directions, light then dark, below the frames above.
    feel_y = {"light": 2400, "dark": 3580}
    play = next(f for f in GAME_FRAMES if f["id"] == "Play")
    for mode in MODES:
        sfx, word = ("", "light") if mode == "light" else ("Dark", "dark")
        x = x0
        for style, name in FEEL.items():
            tag = style.capitalize()
            add(f"Feel{tag}Card{sfx}", f"{name}: the level card, {word}", x, feel_y[mode], 360, 800,
                feel_card_body(mode, style, f"fc{style}{mode}"), mode)
            x += 360 + gap
            add(f"Feel{tag}Game{sfx}", f"{name}: a game in play, {word}", x, feel_y[mode], 360, 800,
                feel_game_body(play, mode, style, f"fg{style}{mode}"), mode)
            x += 360 + gap + (80 if style == "stone" else 0)
    feel_w = 4 * 360 + 3 * gap + 80
    notes["rowFeelLight"] = {"x": x0, "y": feel_y["light"] - 260, "kind": "title1", "maxW": feel_w,
                             "text": "Game feel, light: A. Rune stones, then B. Thread and tags"}
    notes["rowFeelDark"] = {"x": x0, "y": feel_y["dark"] - 260, "kind": "title1", "maxW": feel_w,
                            "text": "Game feel, dark: the same frames"}
    notes["feel"] = {"x": x0 + feel_w + gap, "y": feel_y["light"], "w": 460, "fill": "yellow", "text": FEEL_REVIEW}
    files["Main.dc.html"] = frame_html("Read me", readme_body(), 720, 1160, "light")
    index = {"v": 3, "createdOnFiles": {"v": 1, "at": datetime.datetime.now(datetime.timezone.utc)
                                        .strftime("%Y-%m-%dT%H:%M:%SZ")},
             "title": "Sixth Stone canvas", "launch": {"view": "canvas"}, "pages": [], "boards": boards,
             "order": order, "notes": notes, "designSystems": []}
    for path, text in files.items():
        write(os.path.join(proj, path), text)
    write(os.path.join(proj, "canvas.json"), json.dumps(index, indent=1) + "\n")
    print(f"\nWrote {len(files)} frames and canvas.json to {proj}")


def main():
    write_repo_images()

    print("| | 360 dp phone | 320 dp phone | 48 dp level card |\n| --- | --- | --- | --- |")
    for r in measure_rows():
        print("| " + " | ".join(r) + " |")
    print("\n| | 360 dp phone | 320 dp phone |\n| --- | --- | --- |")
    for r in AROUND:
        print("| " + " | ".join(r) + " |")
    print("\n| What | Pair | Target | Light | Dark |\n| --- | --- | --- | --- | --- |")
    fails = []
    for what, pair, target, lt, dk in contrast_rows():
        t = "–" if target is None else f"{target:g}"
        print(f"| {what} | {pair} | {t} | {lt:.2f} | {dk:.2f} |")
        if target is not None and min(lt, dk) < target:
            fails.append(pair)
    print("\nFAILS: " + ", ".join(fails) if fails else "\nEvery pair with a target meets it.")
    print("\n| View | Light: Ember | Light: Moss | Dark: Ember | Dark: Moss |\n| --- | --- | --- | --- | --- |")
    for r in fog_rows():
        print("| " + " | ".join(r) + " |")
    for f in GAME_FRAMES:
        st = f["state"]
        print(f"{f['id']}: {len(st.free)} free, danger {st.danger}")

    if "--canvas" in sys.argv:
        write_canvas(sys.argv[sys.argv.index("--canvas") + 1])


if __name__ == "__main__":
    main()
