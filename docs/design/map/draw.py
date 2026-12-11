"""Draw Sixth Stone's map page for D-07, World 1, and check it.

Writes, next to this file:
  page.svg     World 1's whole page in progress, light and dark
  stones.svg   a level stone in each state, at actual size and twice, with its
               touch circle
and prints the tables used on ../map.md. It exits with 1 if a check fails.

The canvas frames (the whole page, the map as it opens, the level card over
it, the page with its boss beaten, and the measurements) are written by
../board/draw.py --canvas, which calls add_canvas() below.

Run from the repository root:  python3 docs/design/map/draw.py
Needs only Python 3. Colours, stones, slabs and the level card come from
../board/draw.py (D-01), and through it from ../looks and ../stones.
"""

import html
import importlib.util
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


board = _load("board", ["board", "draw.py"])
stones, looks, LOOK, MODES = board.stones, board.looks, board.LOOK, board.MODES

# ---------------------------------------------------------------------------
# Sizes, in dp, on a 360 by 800 dp phone.
# ---------------------------------------------------------------------------

W, SCREEN_H = 360, 800
STEP = 80             # from one level stone to the next, up the page
STONE = 44            # a level stone's box; its outline is a standing stone inside it
CURRENT = 56          # the next level's stone, on a hatched foot
CURRENT_FOOT = 4
TOUCH = 64            # the touch circle round every level stone
MIN_TOUCH = 48        # Material's least touch target
EDGE, LOCKED_EDGE = 2.0, 1.5
HALO = 3              # Paper round a stone, so the path never touches it
NUM, NUM_CURRENT = 16, 20  # the level's number, Figtree extra bold
STAR = 14             # a star stone under a passed level
STAR_GAP = 2
STAR_TOP = 26         # from the stone's centre to the top of its stars
RING_R, RING_W = 29, 2.5      # a boss's stone ring, Pencil
NEXT_R, NEXT_W = 34, 2.0      # the next level's ring, Ember, drawn twice
PATH_W = 3.0                  # the way walked, Ember
DOT_W, DOT_EVERY = 2.4, 7     # the way ahead, Graphite dots
BEND = 0.08                   # a path segment bows sideways by this share of its length
STANDIN_EDGE, STANDIN_DASH = 1.2, (5, 4)

# The screen's parts that stay put while the page scrolls under them. Their
# places are the core's map; how they are drawn is Sixth Stone's.
HEAD_H = 124                          # paper behind the header
SETTINGS = (300, 20, 48, 48)          # x, y, w, h: a 40 dp stone in a 48 dp button
TODAY = (192, 84, 156, 64)            # Today's puzzle, a Card slab on its foot
MARGIN = [("Shop", 576), ("Stats", 644), ("Rules", 712)]
MARGIN_X, MARGIN_W, MARGIN_H = 4, 56, 64
VS = (176, 696, 172, 80)              # 1 vs 1, a Card slab on its foot
REST_Y = 560                          # where the next level sits on the screen as the map opens

# ---------------------------------------------------------------------------
# World 1's page. y runs down the page from its top; the path climbs from the
# start place at the foot to the boss's lair at the top.
# ---------------------------------------------------------------------------

LEVEL_X = [196, 262, 290, 236, 140, 112, 150, 226, 288, 250, 112, 150, 228, 284, 200]
Y1 = 1536                             # level 1


def level_y(n):
    return Y1 - (n - 1) * STEP - (STEP if n > 10 else 0)  # the chest takes one step after 10


LEVELS = {n: (LEVEL_X[n - 1], level_y(n)) for n in range(1, 16)}
CHEST = (176, level_y(10) - STEP)
START = (180, Y1 + 96)
PAGE_H = START[1] + 128
MINI_BOSS, BOSS = 8, 15
BOSS_NAME = "Thistle"
WAY_OUT = (330, 250)                  # the path's bend round the lair, on to World 2

# Stars won on each passed level. Level 4 was passed on a draw: a 5-point
# level that counts a draw as a pass gives no star.
STARS_PROGRESS = {1: 3, 2: 3, 3: 2, 4: 0, 5: 2, 6: 1}
STARS_BEATEN = {1: 3, 2: 3, 3: 2, 4: 0, 5: 2, 6: 1, 7: 3, 8: 2, 9: 3, 10: 3, 11: 1, 12: 2, 13: 3, 14: 3, 15: 2}
CURRENT_LEVEL = 7

# The doodles from the map sheets, as stand-ins: picture name, prompt, the box
# it fills (x, y, w, h), and whether it sits on the path.
NATURE = 7   # Prompt 7: map-world-1-nature
PLACES = 8   # Prompt 8: map-world-1-places
CHEST_PROMPT = 4  # Prompt 4: chest, shared by every world (the core's, if it has one)
DOODLES = [
    ("cloud", NATURE, 24, 120, 80, 44),
    ("grass_small", NATURE, 60, 480, 20, 16),
    ("grass_short", NATURE, 300, 552, 24, 20),
    ("clover", NATURE, 290, 692, 56, 48),
    ("moss", NATURE, 24, 786, 72, 40),
    ("fern", NATURE, 28, 900, 48, 72),
    ("ladybird", NATURE, 300, 1100, 40, 32),
    ("snail", NATURE, 286, 1216, 56, 40),
    ("daisies", NATURE, 20, 1262, 64, 56),
    ("hedge", NATURE, 24, 1400, 96, 44),
    ("hill", NATURE, 252, 1556, 100, 52),
    ("grass_tall", NATURE, 52, 1604, 28, 28),
]
LAIR = ("lair", PLACES, LEVELS[BOSS][0] - 68, LEVELS[BOSS][1] - 152, 136, 104)
PLACES_ON_PATH = {
    "start": ("start", PLACES, START[0] - 64, START[1] - 32, 128, 64),
    "chest": ("closed", CHEST_PROMPT, CHEST[0] - 32, CHEST[1] - 24, 64, 48),
}
WORLD_NAME_Y = START[1] + 52          # the world's name at the foot of its page, baseline of "World 1"

# World 2's foot, above World 1's top: seen once World 1's boss is beaten.
W2_START = (START[0], START[1] - PAGE_H)
W2_L1 = (LEVEL_X[0], Y1 - PAGE_H)
W2_PROMPT = 11  # map-world-2-places
BEATEN_TOP = 296  # in the beaten frame, World 1's top edge is this far down the screen

FIG = "Figtree, system-ui, sans-serif"


def text_w(s, size, bold=True):
    """A Figtree line's width, roughly: wide enough to keep labels apart."""
    return len(s) * size * (0.58 if bold else 0.52)


# ---------------------------------------------------------------------------
# Level states
# ---------------------------------------------------------------------------


def level_state(n, phase):
    """passed, current or locked."""
    if phase == "beaten":
        return "passed"
    if n < CURRENT_LEVEL:
        return "passed"
    return "current" if n == CURRENT_LEVEL else "locked"


def stars_of(phase):
    return STARS_BEATEN if phase == "beaten" else STARS_PROGRESS


def star_total(phase):
    return sum(stars_of(phase).values())


def node_open(node, phase):
    """Whether the path up to this node has been walked (or can be now)."""
    if node == "chest":
        return level_state(10, phase) == "passed"
    if isinstance(node, int):
        return level_state(node, phase) != "locked"
    return phase == "beaten"   # the way out to World 2


def path_nodes(phase):
    nodes = [("start", START)]
    for n in range(1, 16):
        nodes.append((n, LEVELS[n]))
        if n == 10:
            nodes.append(("chest", CHEST))
    if phase == "beaten":
        nodes += [("way", WAY_OUT), ("w2start", W2_START), ("w2l1", W2_L1)]
    return nodes


def segments(phase):
    """Each piece of path: (from, to, control point, walked)."""
    nodes = path_nodes(phase)
    out = []
    for k in range(len(nodes) - 1):
        (_, p), (name, q) = nodes[k], nodes[k + 1]
        dx, dy = q[0] - p[0], q[1] - p[1]
        ln = math.hypot(dx, dy)
        side = 1 if k % 2 == 0 else -1
        ctrl = ((p[0] + q[0]) / 2 - dy / ln * BEND * ln * side, (p[1] + q[1]) / 2 + dx / ln * BEND * ln * side)
        out.append((p, q, ctrl, node_open(name, phase)))
    return out


def seg_points(seg, n=24):
    p, q, c, _ = seg
    return [((1 - t) ** 2 * p[0] + 2 * (1 - t) * t * c[0] + t * t * q[0],
             (1 - t) ** 2 * p[1] + 2 * (1 - t) * t * c[1] + t * t * q[1]) for t in (i / n for i in range(n + 1))]


# ---------------------------------------------------------------------------
# Drawing the page (SVG, in page coordinates)
# ---------------------------------------------------------------------------


def stone_path(cx, cy, d, seed):
    """A standing stone in a d dp box, centred on (cx, cy), as on the board."""
    return stones.smooth_path(stones.outline_points("standing", seed, d / 2.3), cx, cy + 1)


def ring(cx, cy, r, seed, amp):
    """A circle drawn by hand: 16 points round it, each nudged up to amp dp
    from the seed, joined by a closed curve."""
    rnd = stones.Rand(seed)
    pts = []
    for k in range(16):
        a = 2 * math.pi * k / 16
        rr = r + amp * (2 * rnd.next() - 1)
        pts.append((rr * math.cos(a), rr * math.sin(a)))
    return stones.smooth_path(pts, cx, cy)


def num(cx, cy, n, size, color):
    return (f'<text x="{cx:.1f}" y="{cy + size * 0.36:.1f}" text-anchor="middle" font-family="{FIG}" '
            f'font-weight="800" font-size="{size}" style="font-feature-settings: \'tnum\'" fill="{color}">{n}</text>')


def star_stones(cx, cy, won, c, seed):
    out = []
    x0 = cx - (3 * STAR + 2 * STAR_GAP) / 2 + STAR / 2
    for k in range(3):
        x, y = x0 + k * (STAR + STAR_GAP), cy + STAR_TOP + STAR / 2
        d = stone_path(x, y, STAR, seed + k)
        got = k < won
        out.append(f'<path d="{d}" fill="{c["you"] if got else c["board"]}" stroke="{c["paper"]}" '
                   f'stroke-width="{1.2 + 2 * 1.5}" stroke-linejoin="round"/>')
        out.append(f'<path d="{d}" fill="{c["you"] if got else c["board"]}" '
                   f'stroke="{c["pencil"] if got else c["graphite"]}" stroke-width="1.2" stroke-linejoin="round"/>')
        out.append(f'<g transform="translate({x:.1f},{y + 1.5:.1f}) scale({STAR / 40:.3f})">'
                   f'{board.star_mark(c["paper"] if got else c["graphite"], True)}</g>')
    return out


def level_stone(n, phase, c, uid):
    """One level stone with everything on it: halo, stone, number, a boss's
    ring and name, stars won, and the next level's ring and word."""
    x, y = LEVELS[n]
    state = level_state(n, phase)
    seed = 100 + n
    out = []
    boss = n in (MINI_BOSS, BOSS)
    if state == "current":
        top, base = stone_path(x, y - CURRENT_FOOT / 2, CURRENT, seed), stone_path(x, y + CURRENT_FOOT / 2, CURRENT, seed)
        out.append(f'<path d="{base}" fill="{c["paper"]}" stroke="{c["paper"]}" stroke-width="{EDGE + 2 * HALO}"/>')
        out.append(f'<path d="{top}" fill="{c["paper"]}" stroke="{c["paper"]}" stroke-width="{EDGE + 2 * HALO}"/>')
        out.append(f'<path d="{base}" fill="{c["board"]}"/>')
        out.append(board.hatch_fill(f"{uid}f{n}", base, c))
        out.append(f'<path d="{base}" fill="none" stroke="{c["pencil"]}" stroke-width="{EDGE}" stroke-linejoin="round"/>')
        out.append(f'<path d="{top}" fill="{c["them"]}" stroke="{c["pencil"]}" stroke-width="{EDGE}" '
                   f'stroke-linejoin="round"/>')
        out.append(num(x, y - CURRENT_FOOT / 2, n, NUM_CURRENT, c["paper"]))
        for k, (seed2, amp) in enumerate(((171, 1.6), (173, 2.4))):
            out.append(f'<path d="{ring(x, y, NEXT_R + 1.5 * k, seed2 + n, amp)}" fill="none" stroke="{c["you"]}" '
                       f'stroke-width="{NEXT_W - 0.6 * k}" stroke-linecap="round"/>')
        out.append(f'<text x="{x + NEXT_R + 8}" y="{y + 5}" font-family="{FIG}" font-weight="800" font-size="14" '
                   f'fill="{c["you"]}">Next</text>')
    else:
        d = stone_path(x, y, STONE, seed)
        passed = state == "passed"
        edge = EDGE if passed else LOCKED_EDGE
        out.append(f'<path d="{d}" fill="{c["paper"]}" stroke="{c["paper"]}" stroke-width="{edge + 2 * HALO}"/>')
        out.append(f'<path d="{d}" fill="{c["board"] if passed else c["paper"]}" '
                   f'stroke="{c["pencil"] if passed else c["graphite"]}" stroke-width="{edge}" stroke-linejoin="round"/>')
        out.append(num(x, y, n, NUM, c["pencil"] if passed else c["graphite"]))
        if passed:
            out += star_stones(x, y, stars_of(phase).get(n, 0), c, 30 + 3 * n)
    if boss:
        out.insert(0, f'<path d="{ring(x, y, RING_R, 90 + n, 1.4)}" fill="none" '
                      f'stroke="{c["pencil"] if state != "locked" else c["graphite"]}" stroke-width="{RING_W}"/>')
        out.insert(0, f'<path d="{ring(x, y, RING_R, 90 + n, 1.4)}" fill="{c["paper"]}" stroke="{c["paper"]}" '
                      f'stroke-width="{RING_W + 2 * HALO}"/>')
        out.append(f'<text x="{x}" y="{boss_label_y(n, phase) + 12}" text-anchor="middle" font-family="{FIG}" '
                   f'font-weight="800" font-size="12" fill="{c["them"]}">{BOSS_NAME}</text>')
    return out


def boss_label_y(n, phase):
    """The top of a boss's name under its stone: under the stars once passed."""
    x, y = LEVELS[n]
    return y + (STAR_TOP + STAR + 2 if level_state(n, phase) == "passed" else RING_R + 4)


def standin_parts(item):
    """A stand-in's box and where its two lines go: inside when they fit,
    else under the box. Returns (box, label box, lines inside?)."""
    name, prompt, x, y, w, h = item
    lw = max(text_w(name, 12), text_w(f"Prompt {prompt}", 11, False))
    if lw + 8 <= w and h >= 34:
        return (x, y, w, h), None, True
    lx = x + w / 2 - lw / 2
    return (x, y, w, h), (lx, y + h + 2, lw, 30), False


def standin(item, c):
    name, prompt, x, y, w, h = item
    box, lab, inside = standin_parts(item)
    out = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="6" fill="{c["paper"]}" stroke="{c["graphite"]}" '
           f'stroke-width="{STANDIN_EDGE}" stroke-dasharray="{STANDIN_DASH[0]} {STANDIN_DASH[1]}"/>']
    if inside:
        cx, ty = x + w / 2, y + h / 2 - 2
    else:
        cx, ty = x + w / 2, y + h + 14
    out.append(f'<text x="{cx}" y="{ty:.1f}" text-anchor="middle" font-family="{FIG}" font-weight="700" '
               f'font-size="12" fill="{c["pencil"]}">{html.escape(name)}</text>')
    out.append(f'<text x="{cx}" y="{ty + 13:.1f}" text-anchor="middle" font-family="{FIG}" font-weight="500" '
               f'font-size="11" fill="{c["graphite"]}">Prompt {prompt}</text>')
    return out


def world_name(c, y, world, name, width):
    """The world's number and name at the foot of its page, with a Moss thread."""
    return [f'<text x="24" y="{y}" font-family="{FIG}" font-weight="700" font-size="14" '
            f'fill="{c["graphite"]}">World {world}</text>',
            f'<text x="24" y="{y + 30}" font-family="Fraunces, serif" font-weight="600" font-size="24" '
            f'fill="{c["pencil"]}">{html.escape(name)}</text>',
            f'<path d="M23,{y + 39} Q{24 + width * 0.4:.0f},{y + 35} {24 + width * 0.7:.0f},{y + 38} '
            f'T{24 + width},{y + 37}" fill="none" stroke="{c["them"]}" stroke-width="2.2" stroke-linecap="round"/>']


def page_svg(mode, phase, uid):
    """Everything on the page, in page coordinates. In the beaten phase World
    2's foot is drawn above the page's top edge, at negative y."""
    c = LOOK[mode]
    out = []
    for item in DOODLES:
        out += standin(item, c)
    lair = (("lair_beaten" if phase == "beaten" else "lair"),) + LAIR[1:]
    out += standin(lair, c)
    # The path: the way ahead in Graphite dots under the way walked in Ember.
    segs = segments(phase)
    for walked in (False, True):
        for p, q, ctrl, w in segs:
            if w != walked:
                continue
            d = f"M{p[0]:.1f},{p[1]:.1f} Q{ctrl[0]:.1f},{ctrl[1]:.1f} {q[0]:.1f},{q[1]:.1f}"
            if walked:
                out.append(f'<path d="{d}" fill="none" stroke="{c["you"]}" stroke-width="{PATH_W}" '
                           f'stroke-linecap="round"/>')
            else:
                out.append(f'<path d="{d}" fill="none" stroke="{c["graphite"]}" stroke-width="{DOT_W}" '
                           f'stroke-linecap="round" stroke-dasharray="0.01 {DOT_EVERY}"/>')
    # The places on the path sit over its ends.
    for key in ("start", "chest"):
        out += standin(PLACES_ON_PATH[key], c)
    out += world_name(c, WORLD_NAME_Y, 1, "Mossy Meadow", 157)
    if phase == "beaten":
        w2 = ("start", W2_PROMPT, W2_START[0] - 64, W2_START[1] - 32, 128, 64)
        out += standin(w2, c)
        out += world_name(c, WORLD_NAME_Y - PAGE_H, 2, "Foggy Fen", 112)
    for n in range(1, 16):
        out += level_stone(n, phase, c, uid)
    return out


def level_label(n, phase):
    state = level_state(n, phase)
    boss = {MINI_BOSS: f", mini-boss: {BOSS_NAME}", BOSS: f", boss: {BOSS_NAME}"}.get(n, "")
    if state == "current":
        return f"Level {n}{boss}, next"
    if state == "locked":
        return f"Level {n}{boss}, locked"
    s = stars_of(phase).get(n, 0)
    return f"Level {n}{boss}, {s} star{'' if s == 1 else 's'}"


def level_buttons(phase, dy, top=0, bottom=None):
    """A button over each level stone, its touch circle's size, at the stone's
    place on the screen (page y + dy). Locked levels are shown, not tapped."""
    out = []
    for n, (x, y) in LEVELS.items():
        sy = y + dy
        if sy + TOUCH / 2 < top or (bottom is not None and sy - TOUCH / 2 > bottom):
            continue
        dis = " disabled" if level_state(n, phase) == "locked" else ""
        out.append(f'<button type="button"{dis} aria-label="{html.escape(level_label(n, phase))}" '
                   f'style="position: absolute; left: {x - TOUCH / 2}px; top: {sy - TOUCH / 2}px; width: {TOUCH}px; '
                   f'height: {TOUCH}px; border: none; border-radius: 50%; background: transparent; padding: 0"></button>')
    return out


# ---------------------------------------------------------------------------
# The screen: the page scrolled under the parts that stay put
# ---------------------------------------------------------------------------


def cog_mark(col):
    teeth = " ".join(f"M{5.6 * math.cos(math.radians(a)):.2f},{5.6 * math.sin(math.radians(a)):.2f} "
                     f"L{8.8 * math.cos(math.radians(a)):.2f},{8.8 * math.sin(math.radians(a)):.2f}"
                     for a in range(0, 360, 45))
    return (f'<circle r="5.4" fill="none" stroke="{col}" stroke-width="2.2"/><circle r="1.8" fill="{col}"/>'
            f'<path d="{teeth}" stroke="{col}" stroke-width="2.6" stroke-linecap="round"/>')


def shop_mark(col):
    return (f'<path d="M-7,-2 H7 L6,8 H-6 Z M-3.5,-2 V-4.5 A3.5,3.5 0 0 1 3.5,-4.5 V-2" fill="none" '
            f'stroke="{col}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>')


def stats_mark(col):
    return (f'<path d="M-6,8 V2 M0,8 V-6 M6,8 V-2 M-8.5,8.5 H8.5" fill="none" stroke="{col}" stroke-width="2.4" '
            f'stroke-linecap="round"/>')


def rules_mark(col):
    return (f'<path d="M-3.6,-3.6 A3.8,3.8 0 1 1 1.4,0.2 Q0,0.9 0,2.6 V3.4" fill="none" stroke="{col}" '
            f'stroke-width="2.4" stroke-linecap="round"/><circle cx="0" cy="7.4" r="1.4" fill="{col}"/>')


MARKS = {"Shop": shop_mark, "Stats": stats_mark, "Rules": rules_mark}


def fixed_parts(c, uid, stars):
    out = []
    # The header, on paper so the page passes under it.
    out.append(f'<div style="position: absolute; left: 0; top: 0; width: {W}px; height: {HEAD_H}px; '
               f'background-color: {c["paper"]}"></div>')
    star = board.standing_stone_svg(18, c["you"], c["pencil"], lambda col: board.star_mark(col), c["paper"], 24,
                                    uid + "hs", 1.4)
    out.append(f'<div style="position: absolute; left: 24px; top: 24px">'
               f'<div style="font-weight: 700; font-size: 14px; line-height: 20px; color: {c["graphite"]}">World 1</div>'
               f'<h1 style="position: relative; margin: 0; font-family: Fraunces, serif; font-weight: 600; '
               f'font-size: 30px; line-height: 38px">Mossy Meadow{board.underline(c["them"], 196)}</h1>'
               f'<div style="margin-top: 8px; display: flex; align-items: center; gap: 6px; font-weight: 700; '
               f'font-size: 14px; line-height: 20px">{star}<span style="font-feature-settings: \'tnum\'">{stars} of 45'
               f'</span><span style="font-weight: 500; color: {c["graphite"]}">stars</span></div></div>')
    x, y, w, h = SETTINGS
    cog = board.standing_stone_svg(40, c["board"], c["pencil"], cog_mark, c["pencil"], 17, uid + "set")
    out.append(f'<button type="button" aria-label="Settings" style="position: absolute; left: {x}px; top: {y}px; '
               f'width: {w}px; height: {h}px; border: none; background: transparent; padding: 0; display: flex; '
               f'align-items: center; justify-content: center">{cog}</button>')
    # Today's puzzle: a Card slab on its foot.
    x, y, w, h = TODAY
    out.append(f'<button type="button" style="position: absolute; left: {x}px; top: {y}px; width: {w}px; '
               f'height: {h}px; border: none; background: transparent; padding: 0 0 {board.FOOT}px; text-align: left; '
               f'font-family: inherit; color: {c["pencil"]}">{board.slab(w, h, c["card"], c, uid + "tp", 29, 14)}'
               f'<span style="position: relative; display: block; padding: 0 16px">'
               f'<span style="display: block; font-weight: 800; font-size: 15px; line-height: 20px">Today\'s puzzle</span>'
               f'<span style="display: block; font-weight: 500; font-size: 12px; line-height: 16px; '
               f'color: {c["graphite"]}">Streak 6</span></span></button>')
    # The margin's small stones, near the thumb.
    for k, (word, top) in enumerate(MARGIN):
        st = board.standing_stone_svg(40, c["board"], c["pencil"], MARKS[word], c["pencil"], 41 + k, uid + word)
        out.append(f'<button type="button" style="position: absolute; left: {MARGIN_X}px; top: {top}px; '
                   f'width: {MARGIN_W}px; height: {MARGIN_H}px; border: none; background: transparent; padding: 0; '
                   f'display: flex; flex-direction: column; align-items: center; font-family: inherit; '
                   f'color: {c["pencil"]}">{st}<span style="font-weight: 700; font-size: 12px; line-height: 16px; '
                   f'margin-top: 2px">{word}</span></button>')
    # 1 vs 1: games outside the levels, in the bottom right corner.
    x, y, w, h = VS
    out.append(f'<button type="button" aria-label="1 vs 1: the computer or a friend. No levels, any board." '
               f'style="position: absolute; left: {x}px; top: {y}px; width: {w}px; height: {h}px; border: none; '
               f'background: transparent; padding: 0 0 {board.FOOT}px; text-align: left; font-family: inherit; '
               f'color: {c["graphite"]}">{board.slab(w, h, c["card"], c, uid + "vs", 31, 14)}'
               f'<span style="position: relative; display: block; padding: 0 14px">'
               f'<span style="display: block; font-weight: 800; font-size: 22px; line-height: 28px">'
               f'<span style="color: {c["you"]}">1</span> <span style="color: {c["pencil"]}">vs</span> '
               f'<span style="color: {c["them"]}">1</span></span>'
               f'<span style="display: block; font-weight: 500; font-size: 12px; line-height: 16px">the computer or a '
               f'friend</span><span style="display: block; font-weight: 500; font-size: 12px; line-height: 16px">'
               f'no levels, any board</span></span></button>')
    return out


def scroll_for(phase):
    """How far down the page the screen's top is (negative: into World 2)."""
    return LEVELS[CURRENT_LEVEL][1] - REST_Y if phase == "progress" else -BEATEN_TOP


def screen_body(mode, phase, uid):
    c = LOOK[mode]
    s = scroll_for(phase)
    label = ("World 1's map page as it opens: levels 1 to 6 passed, level 7 next, the mini-boss at 8 and the chest "
             "after 10 still ahead" if phase == "progress" else
             "The top of World 1's page with Thistle beaten, its pennant fallen, and the path on to World 2")
    out = [f'<svg width="{W}" height="{SCREEN_H}" viewBox="0 0 {W} {SCREEN_H}" role="img" '
           f'aria-label="{html.escape(label)}" style="position: absolute; left: 0; top: 0">'
           f'<g transform="translate(0,{-s})">{"".join(page_svg(mode, phase, uid))}</g></svg>']
    out += level_buttons(phase, -s, HEAD_H, SCREEN_H)
    out += fixed_parts(c, uid, star_total(phase))
    return "".join(out)


def page_body(mode, uid):
    """The whole page in progress, as tall as it is: what scrolls."""
    label = ("World 1's whole map page in progress: the start place at the foot, 15 level stones up the path, "
             "levels 1 to 6 passed, 7 next, the mini-boss at 8, the chest after 10 and Thistle's lair at 15")
    return (f'<svg width="{W}" height="{PAGE_H}" viewBox="0 0 {W} {PAGE_H}" role="img" '
            f'aria-label="{html.escape(label)}" style="position: absolute; left: 0; top: 0">'
            f'{"".join(page_svg(mode, "progress", uid))}</svg>' + "".join(level_buttons("progress", 0)))


def card_body(mode, uid):
    """D-01's level card for level 7, over the map as it opens."""
    behind = screen_body(mode, "progress", uid + "m")
    return board.level_card_body(mode, uid, behind=behind)


# ---------------------------------------------------------------------------
# Checks
# ---------------------------------------------------------------------------


def rects_overlap(a, b, pad=0.0):
    ax, ay, aw, ah = a
    bx, by, bw, bh = b
    return ax < bx + bw + pad and bx < ax + aw + pad and ay < by + bh + pad and by < ay + ah + pad


def circle_rect(cx, cy, r, rect):
    x, y, w, h = rect
    nx, ny = min(max(cx, x), x + w), min(max(cy, y), y + h)
    return math.hypot(cx - nx, cy - ny) < r


def point_rect(px, py, rect, pad):
    x, y, w, h = rect
    return x - pad < px < x + w + pad and y - pad < py < y + h + pad


def stars_box(n):
    x, y = LEVELS[n]
    w = 3 * STAR + 2 * STAR_GAP
    return (x - w / 2, y + STAR_TOP, w, STAR + 2)


def boss_label_box(n, phase):
    w = text_w(BOSS_NAME, 12)
    return (LEVELS[n][0] - w / 2, boss_label_y(n, phase), w, 16)


def next_label_box():
    x, y = LEVELS[CURRENT_LEVEL]
    return (x + NEXT_R + 8, y - 10, text_w("Next", 14), 20)


def stone_box(d, seeds):
    ws, hs = [], []
    for seed in seeds:
        pts = stones.outline_points("standing", seed, d / 2.3)
        ws.append(max(p[0] for p in pts) - min(p[0] for p in pts))
        hs.append(max(p[1] for p in pts) - min(p[1] for p in pts))
    return max(ws), max(hs)


def fixed_rects():
    rects = [("the header", (0, 0, W, HEAD_H)), ("Settings", SETTINGS), ("Today's puzzle", TODAY), ("1 vs 1", VS)]
    rects += [(word, (MARGIN_X, top, MARGIN_W, MARGIN_H)) for word, top in MARGIN]
    return rects


def checks():
    """Every check, as (what, passed, detail)."""
    out = []
    sw, sh = stone_box(STONE, [100 + n for n in LEVELS])
    cw, ch = stone_box(CURRENT, [100 + CURRENT_LEVEL])
    out.append(("Every level stone's touch target is at least 48 dp", TOUCH >= MIN_TOUCH,
                f"{TOUCH} dp circle round every level stone"))
    out.append(("Each stone fits inside its touch circle",
                math.hypot(sw, sh) / 2 <= TOUCH / 2 and math.hypot(cw, ch + CURRENT_FOOT) / 2 <= TOUCH / 2 + 4,
                f"stones at most {sw:.0f} by {sh:.0f} dp, the next level's {cw:.0f} by {ch:.0f} dp"))
    gaps = [math.hypot(LEVELS[a][0] - LEVELS[b][0], LEVELS[a][1] - LEVELS[b][1]) - TOUCH
            for a in LEVELS for b in LEVELS if a < b]
    out.append(("No two touch circles overlap", min(gaps) >= 0, f"closest {min(gaps):.0f} dp apart"))
    edge = min(min(x, W - x) - TOUCH / 2 for x, _ in LEVELS.values())
    out.append(("Every touch circle is inside the screen's width", edge >= 0, f"closest {edge:.0f} dp from the edge"))
    # Stand-ins: inside the page, apart from each other, the stones, the stars,
    # the labels and the path.
    items = DOODLES + [LAIR] + list(PLACES_ON_PATH.values())
    foot = []
    for it in items:
        box, lab, _ = standin_parts(it)
        foot.append((it[0], [box] + ([lab] if lab else [])))
    bad = []
    for name, rs in foot:
        for r in rs:
            if r[0] < 0 or r[0] + r[2] > W or r[1] < 0 or r[1] + r[3] > PAGE_H:
                bad.append(f"{name} past the page's edge")
    for i, (a, ra) in enumerate(foot):
        for b, rb in foot[i + 1:]:
            if any(rects_overlap(x, y, 4) for x in ra for y in rb):
                bad.append(f"{a} and {b}")
    others = [(f"level {n}", None, LEVELS[n]) for n in LEVELS]
    marks = [(f"level {n}'s stars", stars_box(n)) for n in LEVELS] + \
            [(f"{BOSS_NAME}'s name at {n}", boss_label_box(n, ph)) for n in (MINI_BOSS, BOSS)
             for ph in ("progress", "beaten")] + [("Next", next_label_box())]
    path = [pt for ph in ("progress", "beaten") for seg in segments(ph) for pt in seg_points(seg)]
    for name, rs in foot:
        on_path = name in ("start", "closed")
        for r in rs:
            for o, _, (x, y) in others:
                if circle_rect(x, y, TOUCH / 2, r):
                    bad.append(f"{name} and {o}'s touch circle")
            for o, mr in marks:
                if rects_overlap(r, mr, 2):
                    bad.append(f"{name} and {o}")
            if not on_path and any(point_rect(px, py, r, PATH_W / 2 + 2) for px, py in path if py > 0):
                bad.append(f"{name} and the path")
    out.append(("No stand-in covers another, a stone's touch circle, the stars, a label or the path", not bad,
                "; ".join(sorted(set(bad))) or f"{len(items)} stand-ins, all clear"))
    nb = next_label_box()
    hit = [pt for seg in segments("progress") for pt in seg_points(seg) if point_rect(*pt, nb, PATH_W / 2)]
    out.append(("\"Next\" is clear of the path", not hit, "clear" if not hit else f"{len(hit)} points"))
    # As the map opens: the next level is clear of everything that stays put.
    s = scroll_for("progress")
    x, y = LEVELS[CURRENT_LEVEL]
    hits = [n for n, r in fixed_rects() if circle_rect(x, y - s, TOUCH / 2, r) or rects_overlap(
        (nb[0], nb[1] - s, nb[2], nb[3]), r)]
    out.append(("As the map opens, the next level and \"Next\" are clear of the header, Settings, Today's puzzle, "
                "the margin and 1 vs 1", not hits, ", ".join(hits) or f"level {CURRENT_LEVEL} at {REST_Y} dp down"))
    # In the beaten frame, the boss's stone, stars and name are in sight.
    s = scroll_for("beaten")
    bx, by = LEVELS[BOSS]
    lab = boss_label_box(BOSS, "beaten")
    hits = [n for n, r in fixed_rects() if circle_rect(bx, by - s, RING_R, r) or
            rects_overlap((lab[0], lab[1] - s, lab[2], lab[3]), r)]
    out.append(("With the boss beaten, its stone and name are clear of the parts that stay put", not hits,
                ", ".join(hits) or "clear"))
    total = sum(STARS_PROGRESS.values())
    out.append(("The header's stars add up", all(0 <= v <= 3 for v in STARS_BEATEN.values()) and
                set(STARS_PROGRESS) == {n for n in LEVELS if n < CURRENT_LEVEL} and
                all(STARS_BEATEN[n] >= STARS_PROGRESS[n] for n in STARS_PROGRESS),
                f"{total} of 45 in progress, {star_total('beaten')} of 45 with the boss beaten"))
    names = {it[0] for it in DOODLES}
    sheet = ["clover", "moss", "daisies", "fern", "ladybird", "snail", "hedge", "hill", "cloud", "grass_tall",
             "grass_short", "grass_small"]
    out.append(("Every stand-in names a picture of Prompt 7 or 8", names <= set(sheet) and LAIR[0] == "lair" and
                PLACES_ON_PATH["start"][0] == "start",
                f"{len(names)} of the {len(sheet)} nature pictures, the lair (unbeaten and beaten) and the start"))
    for what, pair, target, lt, dk in contrast_rows():
        out.append((f"Contrast: {what}", min(lt, dk) >= target, f"{pair}: {lt:.2f} light, {dk:.2f} dark, {target:g} "
                    f"needed"))
    return out


def contrast_rows():
    rows = [
        ("Number on a passed level", "Pencil on board", 4.5, "pencil", "board"),
        ("Number on the next level", "Paper on Moss", 4.5, "paper", "them"),
        ("Number on a locked level", "Graphite on paper", 4.5, "graphite", "paper"),
        ("A locked stone's outline", "Graphite on paper", 3, "graphite", "paper"),
        ("The way walked", "Ember on paper", 3, "you", "paper"),
        ("The way ahead, dotted", "Graphite on paper", 3, "graphite", "paper"),
        ("\"Next\" and its ring", "Ember on paper", 4.5, "you", "paper"),
        ("A boss's name under its stone", "Moss on paper", 4.5, "them", "paper"),
        ("World's name, stars, margin words", "Pencil on paper", 4.5, "pencil", "paper"),
        ("\"World 1\", \"stars\", stand-in prompt", "Graphite on paper", 4.5, "graphite", "paper"),
        ("Today's puzzle, \"vs\"", "Pencil on card", 4.5, "pencil", "card"),
        ("Streak, 1 vs 1's lines", "Graphite on card", 4.5, "graphite", "card"),
        ("The player's 1", "Ember on card", 4.5, "you", "card"),
        ("The computer's 1", "Moss on card", 4.5, "them", "card"),
        ("A won star on the map", "Ember on paper", 3, "you", "paper"),
    ]
    out = []
    for what, pair, target, a, b in rows:
        vals = [looks.cut2(looks.contrast(LOOK[m][a], LOOK[m][b])) for m in MODES]
        out.append((what, pair, target, *vals))
    return out


# ---------------------------------------------------------------------------
# Measurements
# ---------------------------------------------------------------------------


def size_rows():
    sw, sh = stone_box(STONE, [100 + n for n in LEVELS])
    cw, ch = stone_box(CURRENT, [100 + CURRENT_LEVEL])
    tw, th = stone_box(STAR, range(30, 80))
    return [
        ("Level stone", f"a standing stone in a {STONE} dp box, at most {sw:.0f} by {sh:.0f} dp; the level in Figtree "
         f"{NUM} extra bold with tnum"),
        ("Passed", f"Board fill, {EDGE:g} dp Pencil edge, Pencil number; its stars under it"),
        ("Next", f"a {CURRENT} dp stone, at most {cw:.0f} by {ch:.0f} dp, in Moss with a {EDGE:g} dp Pencil edge, on a "
         f"{CURRENT_FOOT} dp hatched foot; the number in Figtree {NUM_CURRENT} extra bold Paper; an Ember ring drawn "
         f"twice, {2 * NEXT_R} dp across, {NEXT_W:g} and {NEXT_W - 0.6:g} dp; \"Next\" in Figtree 14 extra bold Ember, "
         f"8 dp outside the ring"),
        ("Locked", f"Paper fill, {LOCKED_EDGE:g} dp Graphite edge, Graphite number; not tappable"),
        ("Halo round a stone", f"{HALO} dp of Paper, so the path never touches a stone"),
        ("Touch circle", f"{TOUCH} dp round every level stone (Material asks for {MIN_TOUCH} dp at least)"),
        ("From one level to the next", f"{STEP} dp up the page; the chest takes one more step after level 10; "
         f"levels stand {min(LEVEL_X)} to {max(LEVEL_X)} dp from the left"),
        ("Stars", f"three standing stones in a {STAR} dp box, {STAR_GAP} dp apart, their top {STAR_TOP} dp under the "
         f"stone's centre: won in Ember with a Pencil edge and a Paper star; not won in Board with a Graphite edge "
         f"and star; each with a 1.5 dp Paper halo"),
        ("A boss's stone", f"the level stone in a {RING_W:g} dp Pencil ring, {2 * RING_R} dp across, drawn by hand "
         f"(Graphite while locked); its name in Figtree 12/16 extra bold Moss under the stone, or under its stars"),
        ("The way walked", f"{PATH_W:g} dp Ember, round ends, from stone to stone"),
        ("The way ahead", f"Graphite dots, {DOT_W:g} dp, every {DOT_EVERY} dp"),
        ("A piece of path", f"a curve from centre to centre that bows {BEND * 100:.0f}% of its length to one side, "
         f"the next to the other"),
        ("World's name", "at the foot of its page, 24 dp from the left: \"World 1\" in Figtree 14/20 bold Graphite, "
         "the name in Fraunces 24 with a 2.2 dp Moss thread"),
        ("Stand-in", f"the picture's box in a {STANDIN_EDGE:g} dp dashed Graphite outline, with its picture name in "
         f"Figtree 12 bold Pencil and its prompt in 11 Graphite, inside or under the box"),
        ("Page", f"{W} by {PAGE_H} dp; World 2's page stacks on top of it"),
        ("Scrolling", f"one page scrolls {PAGE_H - SCREEN_H} dp on an {SCREEN_H} dp screen; the map opens with the "
         f"next level {REST_Y} dp down the screen, near the thumb"),
    ]


FIXED = [
    ("Header", f"on {HEAD_H} dp of Paper, 24 dp from the left and top: \"World 1\" in Figtree 14/20 bold Graphite, the "
     "world's name in Fraunces 30/38 with a 2.2 dp Moss thread, then an 18 dp Ember star stone and \"11 of 45\" in "
     "Figtree 14/20 bold with tnum, \"stars\" in Graphite"),
    ("Settings", "a 40 dp stone with a cog carved in, in a 48 dp button, 12 dp from the right and 20 dp from the top"),
    ("Today's puzzle", f"a {TODAY[2]} by {TODAY[3]} dp Card slab on its 5 dp foot, 12 dp from the right, {TODAY[1]} dp "
     "down: \"Today's puzzle\" in Figtree 15/20 extra bold, the streak in 12/16 Graphite"),
    ("Margin", f"Shop, Stats and Rules: 40 dp stones with their mark carved in, the word in Figtree 12/16 bold under "
     f"each, in {MARGIN_W} by {MARGIN_H} dp buttons, {MARGIN_X} dp from the left, {MARGIN[0][1]} dp down and 4 dp "
     "apart"),
    ("1 vs 1", f"a {VS[2]} by {VS[3]} dp Card slab on its 5 dp foot, 12 dp from the right and 24 dp from the bottom: "
     "\"1 vs 1\" in Figtree 22/28 extra bold, the first 1 Ember, the second Moss; two lines in 12/16 Graphite"),
    ("Level card", "D-01's card, over the map dimmed by 45% of a near-black (as on the canvas's LevelCard)"),
]


def standin_rows():
    rows = []
    items = DOODLES + [LAIR, ("lair_beaten",) + LAIR[1:]] + list(PLACES_ON_PATH.values())
    for name, prompt, x, y, w, h in items:
        sheet = {NATURE: "map-world-1-nature", PLACES: "map-world-1-places", CHEST_PROMPT: "chest"}[prompt]
        file = f"{sheet.replace('-', '_')}_{name}.png"
        where = f"{x:g}, {y:g}" if name != "lair_beaten" else "the lair's place, once the boss is beaten"
        rows.append((name, f"{prompt}: {sheet}", file, f"{w} by {h}", where))
    return rows


def measure_svg(mode):
    """The whole page small, with the screen as the map opens marked on it."""
    c = LOOK[mode]
    k = 0.32
    s = scroll_for("progress")
    out = [f'<rect width="{W * k + MEASURE_TEXT_W:.0f}" height="{PAGE_H * k + 20:.0f}" fill="{c["paper"]}"/>',
           f'<g transform="translate(10,10) scale({k})"><rect width="{W}" height="{PAGE_H}" fill="{c["paper"]}" '
           f'stroke="{c["graphite"]}" stroke-width="3"/>{"".join(page_svg(mode, "progress", "ms" + mode))}'
           f'<rect x="0" y="{s}" width="{W}" height="{SCREEN_H}" fill="none" stroke="{c["you"]}" stroke-width="6" '
           f'stroke-dasharray="18 12"/></g>']
    x = W * k + 24
    y0, y1 = 10 + s * k, 10 + (s + SCREEN_H) * k
    out.append(f'<path d="M{x},{y0:.1f} V{y1:.1f} M{x - 4},{y0:.1f} h8 M{x - 4},{y1:.1f} h8" stroke="{c["you"]}" '
               f'stroke-width="1.2"/>')
    out.append(f'<text x="{x + 10}" y="{(y0 + y1) / 2:.1f}" font-family="{FIG}" font-size="13" font-weight="700" '
               f'fill="{c["pencil"]}">the screen, as it opens</text>')
    out.append(f'<text x="{x + 10}" y="{(y0 + y1) / 2 + 18:.1f}" font-family="{FIG}" font-size="13" '
               f'fill="{c["graphite"]}">{SCREEN_H} dp, scrolled {s} dp</text>')
    out.append(f'<path d="M{x},{10} V{10 + PAGE_H * k:.1f}" stroke="{c["graphite"]}" stroke-width="1" '
               f'stroke-dasharray="2 4"/>')
    out.append(f'<text x="{x + 10}" y="{10 + PAGE_H * k - 6:.1f}" font-family="{FIG}" font-size="13" '
               f'fill="{c["graphite"]}">page {PAGE_H} dp, scrolls {PAGE_H - SCREEN_H} dp</text>')
    return out


STONES_CELL, STONES_H = 150, 380  # the stones sheet: one cell per state
STONES_W = 7 * STONES_CELL + 110   # the last cell, the next level, has its word to the right


def stones_svg(mode, scale=2):
    """A level stone in each state, at actual size and enlarged, with its
    touch circle dashed."""
    c = LOOK[mode]
    kinds = [("Locked", "progress", 9), ("Passed, 0 stars", "progress", 4), ("Passed, 2 stars", "progress", 5),
             ("Passed, 3 stars", "progress", 1), ("Mini-boss, locked", "progress", 8), ("Boss, passed", "beaten", 15),
             ("Next", "progress", 7)]
    cell = STONES_CELL
    out = [f'<rect width="{STONES_W}" height="{STONES_H}" fill="{c["paper"]}"/>']
    for i, (label, phase, n) in enumerate(kinds):
        x, y = LEVELS[n]
        cx = i * cell + cell / 2
        one = "".join(level_stone(n, phase, c, f"st{mode}{i}"))
        out.append(f'<g transform="translate({cx - x},{40 - y})">{one}</g>')
        out.append(f'<g transform="translate({cx},{220}) scale({scale}) translate({-x},{-y})">'
                   f'{"".join(level_stone(n, phase, c, f"sb{mode}{i}"))}'
                   f'<circle cx="{x}" cy="{y}" r="{TOUCH / 2}" fill="none" stroke="{c["graphite"]}" '
                   f'stroke-width="{0.8 / scale}" stroke-dasharray="{3 / scale} {3 / scale}"/></g>')
        out.append(f'<text x="{cx}" y="{STONES_H - 14}" text-anchor="middle" font-family="{FIG}" '
                   f'font-size="12" font-weight="700" fill="{c["pencil"]}">{label}</text>')
    return out


def table_html(head, rows, c, widths):
    return board.table_html(head, rows, c, widths)


def measurements_body():
    c = LOOK["light"]
    mw = W * 0.32 + MEASURE_TEXT_W
    out = [f'<div style="padding: 40px; box-sizing: border-box">',
           f'<h1 style="margin: 0; font-family: Fraunces, serif; font-weight: 600; font-size: 36px; line-height: 44px">'
           f'Map measurements</h1>',
           f'<p style="margin: 8px 0 24px; font-size: 16px; line-height: 24px; color: {c["graphite"]}">'
           f'World 1\'s page, in dp, drawn at 1 px per dp. Colours by their names in decision 0003. The same numbers '
           f'are in docs/design/map.md; docs/design/map/draw.py draws the page and checks it.</p>',
           f'<div style="display: flex; gap: 24px; align-items: flex-start">',
           f'<svg width="{mw:.0f}" height="{PAGE_H * 0.32 + 20:.0f}" viewBox="0 0 {mw:.0f} {PAGE_H * 0.32 + 20:.0f}" '
           f'role="img" aria-label="The whole page small, with the screen as the map opens marked on it" '
           f'style="display: block; flex: none">{"".join(measure_svg("light"))}</svg>',
           f'<div style="font-size: 14px; line-height: 20px">'
           f'<p style="margin: 0 0 12px"><b>The layout is the core\'s:</b> one page per world, the pages stacked so '
           f'the path climbs from World 1 to World 2 as the map scrolls up; the header, Settings, Today\'s puzzle, '
           f'the margin and 1 vs 1 stay put while the page scrolls under them.</p>'
           f'<p style="margin: 0 0 12px"><b>How it is drawn is Sixth Stone\'s:</b> kraft paper with no ruled lines, '
           f'level stones, a path walked in Ember, stars as small stones, the boss in a stone ring, and slabs where '
           f'Pinfold has taped notes.</p>'
           f'<p style="margin: 0"><b>Drawing order:</b> stand-ins, the way ahead, the way walked, the start and the '
           f'chest, the world\'s name, then the stones (ring, halo, stone, number, stars, name).</p></div></div>',
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">The level stone</h2>',
           f'<svg width="680" height="{STONES_H * 680 / STONES_W:.0f}" viewBox="0 0 {STONES_W} {STONES_H}" '
           f'role="img" aria-label="A level '
           f'stone in each state, at actual size and twice, with its touch circle" style="display: block">'
           f'{"".join(stones_svg("light"))}</svg>',
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">The page</h2>',
           table_html(["", "360 dp phone"], size_rows(), c, ["26%", "74%"]),
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">What stays put</h2>',
           table_html(["", "360 dp phone"], FIXED, c, ["26%", "74%"]),
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">Stand-ins</h2>',
           table_html(["Picture", "Prompt", "File", "Box, dp", "Top left, dp"], standin_rows(), c,
                      ["16%", "26%", "30%", "12%", "16%"]),
           f'<h2 style="margin: 32px 0 8px; font-size: 20px; line-height: 28px">Checks</h2>',
           table_html(["Check", "Result", "Detail"], [(w, "yes" if ok else "NO", d) for w, ok, d in checks()], c,
                      ["44%", "8%", "48%"]),
           "</div>"]
    return "".join(out)


MEASURE_H = 4400
MEASURE_TEXT_W = 240  # room beside the small page for its labels

REVIEW = """D-07 A map page, for the design gate (D-04):

1. The core's layout: one page per world, scrolling up; the header, Settings, Today's puzzle, the margin (Shop, Stats, Rules) and 1 vs 1 stay put. The map opens with the next level near the thumb.

2. Drawn in stones (decision 0012): no ruled lines, tape or sticky notes. Levels are standing stones, Today's puzzle and 1 vs 1 are slabs on a hatched foot, the margin's icons are small stones.

3. A level stone: passed in Board with its stars as three small stones (Ember when won); next in Moss on a foot, ringed twice in Ember, with "Next"; locked in Paper with a Graphite edge. Level 4 shows 0 stars: passed on a draw.

4. The path: walked in Ember thread, ahead in Graphite dots.

5. Thistle meets you at 8 (the mini-boss) and 15, each stone in a stone ring with its name.

6. Every doodle is a dashed stand-in at its size and place, named by its picture and prompt in illustrations.md.

7. Touch: a 64 dp circle round each level stone; the script checks that none overlap and nothing covers them."""


def add_canvas(add, notes, x0, y0):
    """Add the map's frames to the canvas (called by ../board/draw.py --canvas).
    add(name, title, x, y, w, h, body, mode) writes one frame. Returns the
    lowest y used."""
    failed = [w for w, ok, _ in checks() if not ok]
    assert not failed, "map checks failed: " + "; ".join(failed)
    gap, row_gap = 80, 380
    rows = {"light": y0, "dark": y0 + PAGE_H + row_gap}
    x_end = x0
    for mode in MODES:
        sfx, word = ("", "light") if mode == "light" else ("Dark", "dark")
        x, y = x0, rows[mode]
        add("MapPage" + sfx, f"Map: World 1's whole page in progress, {word}", x, y, W, PAGE_H,
            page_body(mode, f"mp{mode}"), mode)
        x += W + gap
        add("MapScreen" + sfx, f"Map: as it opens, level 7 next, {word}", x, y, W, SCREEN_H,
            screen_body(mode, "progress", f"msc{mode}"), mode)
        x += W + gap
        add("MapCard" + sfx, f"Map: the level card over it, {word}", x, y, W, SCREEN_H, card_body(mode, f"mc{mode}"),
            mode)
        x += W + gap
        add("MapBeaten" + sfx, f"Map: Thistle beaten, the path on to World 2, {word}", x, y, W, SCREEN_H,
            screen_body(mode, "beaten", f"mb{mode}"), mode)
        x += W + gap
        x_end = x
    add("MapMeasurements", "Map measurements", x_end, y0, 760, MEASURE_H, measurements_body(), "light")
    notes["rowMapLight"] = {"x": x0, "y": y0 - 260, "kind": "title1", "maxW": x_end - gap - x0,
                            "text": "Map, light: World 1's whole page, the map as it opens, the level card over it, "
                                    "Thistle beaten"}
    notes["rowMapDark"] = {"x": x0, "y": rows["dark"] - 260, "kind": "title1", "maxW": x_end - gap - x0,
                           "text": "Map, dark: the same frames"}
    notes["d07"] = {"x": x_end + 760 + gap, "y": y0, "w": 420, "fill": "orange", "text": REVIEW}
    return rows["dark"] + PAGE_H


# ---------------------------------------------------------------------------
# Files
# ---------------------------------------------------------------------------


def write_repo_images():
    gap = 40
    body = []
    for k, mode in enumerate(MODES):
        c = LOOK[mode]
        body.append(f'<g transform="translate({k * (W + gap)},0)"><rect width="{W}" height="{PAGE_H}" '
                    f'fill="{c["paper"]}"/>{"".join(page_svg(mode, "progress", "pg" + mode))}</g>')
    board.write(os.path.join(HERE, "page.svg"), board.svg(2 * W + gap, PAGE_H, body))
    body = []
    for k, mode in enumerate(MODES):
        body.append(f'<g transform="translate(0,{k * STONES_H})">{"".join(stones_svg(mode))}</g>')
    board.write(os.path.join(HERE, "stones.svg"), board.svg(STONES_W, 2 * STONES_H, body))


def main():
    write_repo_images()
    print("| | 360 dp phone |\n| --- | --- |")
    for r in size_rows():
        print("| " + " | ".join(r) + " |")
    print("\n| | 360 dp phone |\n| --- | --- |")
    for r in FIXED:
        print("| " + " | ".join(r) + " |")
    print("\n| Picture | Prompt | File | Box, dp | Top left, dp |\n| --- | --- | --- | --- | --- |")
    for r in standin_rows():
        print("| " + " | ".join(r) + " |")
    print("\n| What | Pair | Target | Light | Dark |\n| --- | --- | --- | --- | --- |")
    for what, pair, target, lt, dk in contrast_rows():
        print(f"| {what} | {pair} | {target:g} | {lt:.2f} | {dk:.2f} |")
    print()
    failed = 0
    for what, ok, detail in checks():
        print(f"{'ok  ' if ok else 'FAIL'} {what}: {detail}")
        failed += not ok
    if failed:
        sys.exit(1)


if __name__ == "__main__":
    main()
