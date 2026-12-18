"""Draw the motion mock-ups for docs/design/motion.md (D-03): one GIF per moment,
light and dark, and a strip of key frames for each signature moment.

Run from the repository root (needs Python 3, Google Chrome and ffmpeg; the two
fonts are in ../fonts):

    python3 docs/design/motion/draw.py              # every GIF and strip
    python3 docs/design/motion/draw.py line wake    # only the moments named
    python3 docs/design/motion/draw.py --table      # print the timing table only

Every frame is drawn at 25 frames a second from the times below, which are the
times on motion.md, with D-01's board, stones and screen (../board/draw.py), so
every colour and size follows board.md. Chrome renders the frames in tiled
sheets and ffmpeg cuts them into GIFs. A dark band above each GIF frame names
the step, the sound or vibration that starts, and the time since the moment
began. The band and the grey fingertip are part of the mock-up, not the game.

Two runs write the same bytes: the frames use only local files, and ffmpeg
makes the same GIF from the same frames.
"""

import base64
import concurrent.futures
import functools
import html
import importlib.util
import math
import os
import re
import shutil
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.dont_write_bytecode = True  # leave no __pycache__ beside the other scripts
_spec = importlib.util.spec_from_file_location("board", os.path.join(HERE, "..", "board", "draw.py"))
bd = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(bd)

LOOK, SIZES, State, stones, mix = bd.LOOK, bd.SIZES, bd.State, bd.stones, bd.mix
PHONE = bd.PHONE
W, H = PHONE["w"], PHONE["h"]
BOARD_TOP = 226          # where the board's box starts on a 360 dp phone (board.md)
CX, CY = 180, 154        # the board's centre inside its box
FPS = 25
STEP = 1000 // FPS       # 40 ms a frame
CAP = 30                 # the caption band above each GIF frame, dp
GIF_SCALE = 1.5          # px per dp in the GIFs: 540 px wide, a 360 dp phone at 1.5x
SHEET_SCALE = 2          # px per dp in Chrome
SHEET_PX = 4000          # the largest sheet side, px
CHROME = os.environ.get("CHROME") or next(
    (p for p in ["/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", shutil.which("google-chrome") or "",
                 shutil.which("chromium") or ""] if p and os.path.exists(p)), "google-chrome")
FFMPEG = os.environ.get("FFMPEG", "ffmpeg")
FONTS_CSS = os.path.join(HERE, "..", "fonts", "fonts.css")

# ---------------------------------------------------------------------------
# The times on motion.md, in ms from each moment's 0. Change a time here and on
# the page together.
# ---------------------------------------------------------------------------

SAG = bd.SAG              # a thread's sag at rest: 3.5% of its length

LINE = dict(spin=220, nod_end=340, nod=1.06, sag_peak=0.05, sag_peak_at=400, settle=600, turn=200)
COMPUTER = dict(think_min=400, think_max=1200, wait_min=600)   # its line starts 600 to 1,200 ms after yours
DANGER = dict(draw=250, beat=1500, beats=3, width=4.5)          # still from 250 + 3 x 1500 = 4,750
CLOSED = dict(crack=(220, 420), crack_ink=(420, 700), shake=(220, 370), hatch=(400, 700), scribble=(600, 1100),
              face=1100)
END = dict(off=250, reveal=300, card=(300, 600), head=(600, 900), stars=900, star_gap=300, star=200)
WAKE = dict(walk=(0, 600), dust=(400, 700, 900), rise=(500, 800, 900), carve=(900, 1300), wake=1300,
            ring=(1300, 1900), rune_back=(1750, 1900), answer=1450, answer_gap=80, answer_len=200,
            note=(2100, 2400))
SLAB = dict(sink=50, rise=120)
CHARM = dict(count=200, count_peak=1.35)
SNIP = dict(cut=80, pull=(80, 380), x_out=(380, 480))
FIREFLY = dict(specks=(0, 60, 120), fly=300, wash=(300, 500))
GNOME = dict(tight=100, hop=(100, 400), arc=16, sag=(400, 520), settle=700, sound=320)
MAGPIE = dict(lift=(0, 150), ink=(0, 400), back=(150, 450))
ANNOUNCE = dict(mark=(0, 300), note=(150, 450))
TRICK = dict(mark_out=150, note_out=200)
FIZZLE = dict(breaks=250, note=300, line=600)
ROCK = dict(length=300, angle=4.0)

LENGTHS = {
    "line": LINE["settle"],
    "danger": DANGER["draw"] + DANGER["beat"] * DANGER["beats"],
    "closed": CLOSED["scribble"][1],
    "end": END["stars"] + 3 * END["star_gap"],
    "wake": WAKE["note"][1],
    "snip": SNIP["x_out"][1],
    "firefly": FIREFLY["wash"][1],
    "gnome": GNOME["settle"],
    "magpie": MAGPIE["back"][1],
    "announce": ANNOUNCE["note"][1],
}

# ---------------------------------------------------------------------------
# Easing, as on the series' motion page (Compose's curves).
# ---------------------------------------------------------------------------


def bezier(x1, y1, x2, y2):
    def ease(u):
        if u <= 0:
            return 0.0
        if u >= 1:
            return 1.0
        lo, hi = 0.0, 1.0
        for _ in range(40):
            s = (lo + hi) / 2
            x = 3 * (1 - s) ** 2 * s * x1 + 3 * (1 - s) * s * s * x2 + s ** 3
            lo, hi = (s, hi) if x < u else (lo, s)
        s = (lo + hi) / 2
        return 3 * (1 - s) ** 2 * s * y1 + 3 * (1 - s) * s * s * y2 + s ** 3
    return ease


EASE_OUT = bezier(0, 0, 0.2, 1)        # LinearOutSlowInEasing: things arriving
EASE_IN_OUT = bezier(0.4, 0, 0.2, 1)   # FastOutSlowInEasing: things moving across
EASE_IN = bezier(0.4, 0, 1, 1)         # FastOutLinearInEasing: things leaving


def linear(u):
    return min(1.0, max(0.0, u))


def prog(t, a, b, ease=EASE_OUT):
    """0 before a, 1 after b, eased in between."""
    if t <= a:
        return 0.0
    if t >= b:
        return 1.0
    return ease((t - a) / (b - a))


def bump(t, start, length, peak):
    """1, up to peak and back to 1 over length ms."""
    if t < start or t > start + length:
        return 1.0
    return 1 + (peak - 1) * math.sin(math.pi * (t - start) / length)


def lerp(a, b, k):
    return a + (b - a) * k


def rock(t, start):
    """The opponent's picture rocks once when its face changes: 4 degrees each way."""
    u = t - start
    if u < 0 or u > ROCK["length"]:
        return 0.0
    return ROCK["angle"] * math.sin(2 * math.pi * u / ROCK["length"]) * (1 - u / ROCK["length"])


# ---------------------------------------------------------------------------
# Each moment as a function of its own time t (ms from its 0).
# ---------------------------------------------------------------------------


def line_at(t):
    """A line spun like thread: (drawn share, sag share, nod of the stone it reaches)."""
    k = prog(t, 0, LINE["spin"], EASE_OUT)
    if t < LINE["spin"]:
        sag = 0.0
    elif t < LINE["sag_peak_at"]:
        sag = LINE["sag_peak"] * prog(t, LINE["spin"], LINE["sag_peak_at"], EASE_OUT)
    else:
        sag = lerp(LINE["sag_peak"], SAG, prog(t, LINE["sag_peak_at"], LINE["settle"], EASE_IN_OUT))
    nod = bump(t, LINE["spin"], LINE["nod_end"] - LINE["spin"], LINE["nod"])
    return k, sag, nod


def danger_at(t):
    """A new danger line: (drawn-in share from both ends, stroke width)."""
    k = prog(t, 0, DANGER["draw"], EASE_OUT)
    w = 3.0
    u = t - DANGER["draw"]
    if 0 <= u < DANGER["beat"] * DANGER["beats"]:
        ph = (u % DANGER["beat"]) / DANGER["beat"]
        w = 3.0 + (DANGER["width"] - 3.0) * EASE_IN_OUT(1 - abs(1 - 2 * ph))
    return k, w


def shake_at(t):
    a, b = CLOSED["shake"]
    if t < a or t > b:
        return 0.0
    u = (t - a) / (b - a)
    return 2.0 * math.sin(2 * math.pi * 2 * u) * (1 - u)


def walk_angle(i, n0, n1, t):
    """Stone i walks round the circle from its place on n0 points to n1."""
    k = prog(t, *WAKE["walk"], EASE_IN_OUT)
    return lerp(360 * i / n0, 360 * i / n1, k)


# ---------------------------------------------------------------------------
# The board, drawn from a view: what is on it and how far each thing has got.
# ---------------------------------------------------------------------------


def pt_at(angle, rr=None, cx=CX, cy=CY):
    rr = rr or SIZES["phone"]["poly"]
    a = math.radians(-90 + angle)
    return cx + rr * math.cos(a), cy + rr * math.sin(a)


def tpath(p, q, sag):
    (x1, y1), (x2, y2) = p, q
    s = sag * math.hypot(x2 - x1, y2 - y1)
    return f"M{x1:.2f},{y1:.2f} Q{(x1 + x2) / 2:.2f},{(y1 + y2) / 2 + s:.2f} {x2:.2f},{y2:.2f}"


def tmid(p, q, sag):
    """The middle of a thread, and its angle."""
    (x1, y1), (x2, y2) = p, q
    L = math.hypot(x2 - x1, y2 - y1)
    return ((x1 + x2) / 2, (y1 + y2) / 2 + sag * L / 2), math.degrees(math.atan2(y2 - y1, x2 - x1))


def view(n, **kw):
    v = dict(n=n, angles=[360 * i / n for i in range(n)], lines=[], danger=[], fog=[], closed=None, marks=[],
             cuts=[], rings=[], specks=[], washes=[], drag=None, stone=dict(), hidden=set())
    v.update(kw)
    return v


def L(a, b, side, **kw):
    """A line from a to b (spun from a), in the side's ink."""
    d = dict(a=a, b=b, side=side, k=1.0, sag=SAG, w=3.0, half=None, pa=None, pb=None, over=None, over_k=0.0)
    d.update(kw)
    return d


def board_view(v, mode, uid):
    c = LOOK[mode]
    size = SIZES["phone"]
    pt = [pt_at(a) for a in v["angles"]]
    P = lambda i: pt[i]  # noqa: E731
    s = [f'<circle cx="{CX}" cy="{CY}" r="{size["board"]}" fill="{c["board"]}" stroke="{c["pencil"]}" '
         f'stroke-width="{size["frame"]}"/>',
         f'<circle cx="{CX}" cy="{CY}" r="{size["board"] - size["guide"]}" fill="none" stroke="{c["graphite"]}" '
         f'stroke-width="{bd.GUIDE_W}" stroke-dasharray="{bd.GUIDE_DASH[0]} {bd.GUIDE_DASH[1]}" '
         f'stroke-linecap="round"/>']
    cl = v["closed"]
    if cl:
        tri = cl["tri"]
        tri_d = "M" + " L".join(f"{P(i)[0]:.1f},{P(i)[1]:.1f}" for i in tri) + " Z"
        s.append(f'<clipPath id="tri{uid}"><path d="{tri_d}"/></clipPath>')
        if cl.get("hatch", 1) > 0:
            pale = c["you_pale"] if cl["owner"] == "you" else c["them_pale"]
            xs, ys = [P(i)[0] for i in tri], [P(i)[1] for i in tri]
            hatch, span = [], max(xs) - min(xs) + max(ys) - min(ys)
            k = -span
            while k < span:
                x0 = min(xs) + k
                hatch.append(f"M{x0:.1f},{max(ys):.1f} L{x0 + max(ys) - min(ys):.1f},{min(ys):.1f}")
                k += bd.HATCH_GAP * math.sqrt(2)
            inner = (f'<path d="{" ".join(hatch)}" stroke="{pale}" stroke-width="{bd.HATCH_W}"/>')
            if cl.get("hatch", 1) < 1:
                # The hatching spreads from the corner where the crack starts.
                ox, oy = P(tri[0])
                far = max(math.hypot(P(i)[0] - ox, P(i)[1] - oy) for i in tri)
                s.append(f'<clipPath id="hs{uid}"><circle cx="{ox:.1f}" cy="{oy:.1f}" '
                         f'r="{far * cl["hatch"]:.1f}"/></clipPath>')
                inner = f'<g clip-path="url(#hs{uid})">{inner}</g>'
            s.append(f'<g clip-path="url(#tri{uid})">{inner}</g>')
    for w in v["washes"]:  # Firefly's marks, under the lines
        p, q = P(w["a"]), P(w["b"])
        (mx, my), _ = tmid(p, q, SAG)
        half = math.hypot(q[0] - p[0], q[1] - p[1]) / 2
        s.append(f'<clipPath id="fw{uid}{w["a"]}{w["b"]}"><circle cx="{mx:.1f}" cy="{my:.1f}" '
                 f'r="{half * w["k"] + 1:.1f}"/></clipPath>')
        s.append(f'<path d="{tpath(p, q, SAG)}" fill="none" stroke="{c["you_pale"]}" stroke-width="9" '
                 f'stroke-linecap="round" clip-path="url(#fw{uid}{w["a"]}{w["b"]})"/>')
    for m in v["marks"]:  # a boss's mark on a free path: Moss dots from the middle out
        if m["kind"] != "path":
            continue
        p, q = P(m["a"]), P(m["b"])
        (mx, my), _ = tmid(p, q, SAG)
        half = math.hypot(q[0] - p[0], q[1] - p[1]) / 2
        r = half * m["k"] * (1 - m.get("out", 0)) + 1
        s.append(f'<clipPath id="mp{uid}{m["a"]}{m["b"]}"><circle cx="{mx:.1f}" cy="{my:.1f}" r="{r:.1f}"/>'
                 f'</clipPath>')
        s.append(f'<path d="{tpath(p, q, SAG)}" fill="none" stroke="{c["them"]}" stroke-width="3.2" '
                 f'stroke-dasharray="0.1 7" stroke-linecap="round" clip-path="url(#mp{uid}{m["a"]}{m["b"]})"/>')
    for f in v["fog"]:
        p, q = P(f["a"]), P(f["b"])
        merge = f.get("merge", 0.0)
        ink = mix(c["graphite"], c["them"], merge)
        Lh = math.hypot(q[0] - p[0], q[1] - p[1])
        nx, ny = -(q[1] - p[1]) / Lh, (q[0] - p[0]) / Lh
        gap = size["fog_gap"] * (1 - merge)
        wdt = lerp(size["fog"], size["line"] / 2 + 0.3, merge)
        for side in (-0.5, 0.5):
            o = side * gap
            s.append(f'<path d="{tpath((p[0] + nx * o, p[1] + ny * o), (q[0] + nx * o, q[1] + ny * o), SAG)}" '
                     f'fill="none" stroke="{ink}" stroke-width="{wdt:.2f}" stroke-linecap="round"/>')
    for side in ("them", "you"):
        for ln in v["lines"]:
            if ln["side"] != side:
                continue
            p = ln["pa"] or P(ln["a"])
            q = ln["pb"] or P(ln["b"])
            d = tpath(p, q, ln["sag"])
            dash = ""
            if ln["half"] is not None:  # a snipped thread pulling back into both stones
                h = ln["half"]
                if h < 0.004:
                    continue
                dash = f' pathLength="1" stroke-dasharray="{h:.4f} {1 - 2 * h:.4f} {h:.4f} 2"'
            elif ln["k"] < 1:
                if ln["k"] <= 0:
                    continue
                dash = f' pathLength="1" stroke-dasharray="{ln["k"]:.4f} 2"'
            s.append(f'<path d="{d}" fill="none" stroke="{c[side]}" stroke-width="{ln["w"]:.2f}" '
                     f'stroke-linecap="round"{dash}/>')
            if ln["over"] and ln["over_k"] > 0:  # Magpie: the other ink runs along the thread
                ok = ln["over_k"]
                od = f' pathLength="1" stroke-dasharray="{ok:.4f} 2"' if ok < 1 else ""
                s.append(f'<path d="{d}" fill="none" stroke="{c[ln["over"]]}" stroke-width="{ln["w"]:.2f}" '
                         f'stroke-linecap="round"{od}/>')
    for dg in v["danger"]:
        p, q = P(dg["a"]), P(dg["b"])
        d = tpath(p, q, SAG)
        clip = ""
        if dg.get("k", 1) < 1:
            r = math.hypot(q[0] - p[0], q[1] - p[1]) / 2 * dg["k"] + 0.5
            s.append(f'<clipPath id="dg{uid}{dg["a"]}{dg["b"]}"><circle cx="{p[0]:.1f}" cy="{p[1]:.1f}" r="{r:.1f}"/>'
                     f'<circle cx="{q[0]:.1f}" cy="{q[1]:.1f}" r="{r:.1f}"/></clipPath>')
            clip = f' clip-path="url(#dg{uid}{dg["a"]}{dg["b"]})"'
        s.append(f'<path d="{d}" fill="none" stroke="{c["you"]}" stroke-width="{dg.get("w", 3.0):.2f}" '
                 f'stroke-dasharray="{bd.DANGER_DASH[0]} {bd.DANGER_DASH[1]}" stroke-linecap="butt"{clip}/>')
    if cl:
        tri = cl["tri"]
        ink = c["you"] if cl["owner"] == "you" else c["them"]
        xs, ys = [P(i)[0] for i in tri], [P(i)[1] for i in tri]
        x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
        if cl.get("scribble", 1) > 0:
            zz, k, y = [], 0, y0 + 10
            while y < y1 - 4:
                zz.append((x0 + 6 if k % 2 == 0 else x1 - 6, y))
                y += bd.SCRIBBLE_ROW
                k += 1
            d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in zz)
            sk = cl.get("scribble", 1)
            dash = f' pathLength="1" stroke-dasharray="{sk:.4f} 2"' if sk < 1 else ""
            s.append(f'<path d="{d}" fill="none" stroke="{ink}" stroke-width="{bd.SCRIBBLE_W}" '
                     f'stroke-linejoin="round" stroke-linecap="round" clip-path="url(#tri{uid})"{dash}/>')
        if cl.get("crack", 1) > 0:
            (ax, ay) = P(tri[0])
            bx, by = (P(tri[1])[0] + P(tri[2])[0]) / 2, (P(tri[1])[1] + P(tri[2])[1]) / 2
            Lc = math.hypot(bx - ax, by - ay)
            nx, ny = -(by - ay) / Lc, (bx - ax) / Lc
            cr = []
            for j in range(7):
                tt = j / 6
                off = (5 if j % 2 else -5) if 0 < j < 6 else 0
                cr.append((ax + (bx - ax) * tt + nx * off, ay + (by - ay) * tt + ny * off))
            d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in cr)
            ck = cl.get("crack", 1)
            dash = f' pathLength="1" stroke-dasharray="{ck:.4f} 2"' if ck < 1 else ""
            # The crack runs in Pencil, then blends to the Board colour as the
            # hatching fills in behind it, and stays as a gap through the ink.
            ink = mix(c["pencil"], c["board"], cl.get("crack_ink", 1))
            s.append(f'<path d="{d}" fill="none" stroke="{ink}" stroke-width="{bd.CRACK_W}" '
                     f'stroke-linejoin="miter"{dash}/>')
    for m in v["marks"]:  # a mark on a line: a loop of thread tied round its middle
        if m["kind"] != "loop":
            continue
        p, q = P(m["a"]), P(m["b"])
        (mx, my), ang = tmid(p, q, SAG)
        out = m.get("out", 0.0)
        brk = m.get("break", 0.0)
        sc = (1 - out) * (1 - 0.6 * brk)
        if sc <= 0.02 or m["k"] <= 0:
            continue
        ink = c["them"] if m.get("ink", "them") == "them" else c["graphite"]
        dash = f' pathLength="1" stroke-dasharray="{m["k"]:.3f} 2"' if m["k"] < 1 else ""
        if m.get("dashed"):
            dash = ' stroke-dasharray="3 2.6"'
        loop = "M-11,0 A11,7 0 1 0 11,0 A11,7 0 1 0 -11,0"
        tails = "M2,7 Q5,11 9,14 M-1,7 Q-2,12 -6,15"
        if brk:  # the knot comes undone: the loop opens and its ends fall away
            loop = f"M-11,{3 * brk:.1f} A11,7 0 1 0 11,0 A11,7 0 0 0 {-8 + 3 * brk:.1f},{-5 - 4 * brk:.1f}"
        s.append(f'<g transform="translate({mx:.1f},{my + 10 * brk:.1f}) rotate({ang:.1f}) scale({sc:.3f})">'
                 f'<path d="{loop}" fill="none" stroke="{ink}" stroke-width="2.2" stroke-linecap="round"{dash}/>'
                 + (f'<path d="{tails}" fill="none" stroke="{ink}" stroke-width="2" stroke-linecap="round"/>'
                    if m["k"] >= 1 and not m.get("dashed") else "") + '</g>')
    for cu in v["cuts"]:  # Snip's cut: two short strokes crossing at the middle
        p, q = P(cu["a"]), P(cu["b"])
        (mx, my), ang = tmid(p, q, SAG)
        k = cu["k"]
        if k <= 0:
            continue
        s.append(f'<g transform="translate({mx:.1f},{my:.1f}) rotate({ang:.1f}) scale({k:.3f})">'
                 f'<path d="M-6,-7 L6,7 M6,-7 L-6,7" stroke="{c["pencil"]}" stroke-width="2.2" '
                 f'stroke-linecap="round"/></g>')
    for r in v["rings"]:
        s.append(f'<circle cx="{r["x"]:.1f}" cy="{r["y"]:.1f}" r="{r["r"]:.1f}" fill="none" '
                 f'stroke="{c[r.get("ink", "you")]}" stroke-width="{r["w"]:.2f}"/>')
    for sp in v["specks"]:
        s.append(f'<circle cx="{sp["x"]:.1f}" cy="{sp["y"]:.1f}" r="{sp["r"]:.2f}" fill="{c[sp.get("ink", "graphite")]}"/>')
    if v["drag"]:
        a, (fx, fy) = v["drag"]
        s.append(f'<path d="M{P(a)[0]:.1f},{P(a)[1]:.1f} L{fx:.1f},{fy:.1f}" stroke="{c["graphite"]}" '
                 f'stroke-width="{bd.DRAG_W}" stroke-linecap="round"/>')
        s.append(f'<circle cx="{fx:.1f}" cy="{fy:.1f}" r="14" fill="{c["graphite"]}" fill-opacity="0.18"/>')
    for i in range(v["n"]):
        if i in v["hidden"]:
            continue
        st = v["stone"].get(i, {})
        x, y = P(i)
        lines = bd.stone(i, x, y, size, c, uid).split("\n")
        rune = lines[-1]
        glow = st.get("glow", 0.0)
        if glow:
            rune = rune.replace(f'stroke="{c["pencil"]}"', f'stroke="{mix(c["pencil"], c["you"], glow)}"')
        carve = st.get("carve", 1.0)
        if carve < 1:
            if carve <= 0:
                rune = ""
            else:  # the rune is carved from the top down
                rune = (f'<clipPath id="rc{uid}{i}"><rect x="{x - 9:.1f}" y="{y - 9:.1f}" width="18" '
                        f'height="{18 * carve:.2f}"/></clipPath><g clip-path="url(#rc{uid}{i})">{rune}</g>')
        body = "\n".join(lines[:-1] + [rune])
        sc, rise = st.get("scale", 1.0), st.get("rise", 1.0)
        if rise <= 0:
            continue
        if sc != 1 or rise != 1:
            foot = y + 0.9 * size["r"]
            body = (f'<g transform="translate({x:.2f},{foot:.2f}) scale({sc * min(1.0, 0.5 + rise / 2):.4f},'
                    f'{sc * rise:.4f}) translate({-x:.2f},{-foot:.2f})">{body}</g>')
        s.append(body)
    return "\n".join(s)


# ---------------------------------------------------------------------------
# The screen around the board (D-01's), and the mock-up's own marks.
# ---------------------------------------------------------------------------


def screen(mode, f, v, uid, over=""):
    """One frame: D-01's game screen with the board drawn from the view v, and
    overlays (result card, preview, fingertip) in screen coordinates."""
    c = LOOK[mode]
    g = dict(f)
    g["board_fn"] = lambda m, sk, x, y, u: board_view(v, m, u)
    body = bd.game_body(g, mode, PHONE, uid)
    return (f'<div style="position: relative; width: {W}px; height: {H}px; overflow: hidden; '
            f'background-color: {c["paper"]}; font-family: Figtree, system-ui, sans-serif; color: {c["pencil"]}">'
            f'{body}{over}</div>')


def fingertip(x, y, board=True):
    """The grey fingertip of the mock-up, at a board point or a screen point."""
    yy = y + BOARD_TOP if board else y
    return (f'<div style="position: absolute; left: {x - 17:.1f}px; top: {yy - 17:.1f}px; width: 34px; height: 34px; '
            f'border-radius: 17px; background: rgba(120,120,120,0.42); border: 1.5px solid rgba(255,255,255,0.7); '
            f'box-sizing: border-box"></div>')


def card_slab(mode, top, h, uid, seed=41):
    """A card as a stone slab (decision 0012), from top to the screen's foot."""
    c = LOOK[mode]
    d = bd.wob(10, top, 340, h, 28, seed, 2.2)
    guide = bd.wob(18, top + 8, 324, h - 16, 22, seed, 2.2)
    return (f'<svg width="{W}" height="{H}" viewBox="0 0 {W} {H}" aria-hidden="true" style="position: absolute; '
            f'left: 0; top: 0; overflow: visible"><path d="{d}" fill="{c["card"]}" stroke="{c["pencil"]}" '
            f'stroke-width="2" stroke-linejoin="round"/><path d="{guide}" fill="none" stroke="{c["graphite"]}" '
            f'stroke-width="0.8" stroke-dasharray="1 5" stroke-linecap="round"/></svg>')


def slab_button(mode, x, y, w, h, text, fill, uid, seed, ink=None, press=0.0):
    c = LOOK[mode]
    art = bd.slab(w, h, c[fill], c, uid, seed, 14, sink=press)
    ink = ink or (c["paper"] if fill in ("them", "you") else c["pencil"])
    return (f'<div style="position: absolute; left: {x}px; top: {y}px; width: {w}px; height: {h}px">{art}'
            f'<span style="position: relative; display: block; text-align: center; font-weight: 800; '
            f'font-size: 18px; line-height: {h - bd.FOOT}px; color: {ink}; transform: translateY({bd.FOOT * press:.2f}px)">'
            f'{html.escape(text)}</span></div>')


def write_in(text, k, style):
    """Words written in left to right: shown up to k of their width."""
    return (f'<span style="display: inline-block; white-space: nowrap; clip-path: inset(-20% {100 - 100 * k:.1f}% '
            f'-20% 0); {style}">{html.escape(text)}</span>')


# ---------------------------------------------------------------------------
# Positions. Each is checked with D-01's State: only the triangle shown as
# closed is closed, and the danger lines are the ones the rules give.
# ---------------------------------------------------------------------------

def checked(n, you, them, **kw):
    State(n, you=you, them=them, **kw)
    return you, them


BASE_YOU, BASE_THEM = checked(6, [(0, 3), (1, 4), (2, 5)], [(0, 2), (1, 3), (4, 5), (1, 5)])
DANGER_YOU, DANGER_THEM = checked(6, [(0, 3), (1, 4), (2, 5), (3, 5)], [(0, 2), (1, 3), (4, 5), (1, 5), (0, 4)],
                                  danger=True)
DANGER_LINES = State(6, you=DANGER_YOU, them=DANGER_THEM, danger=True).danger
TRI_YOU, TRI_THEM = checked(6, [(0, 3), (3, 5), (2, 3)], [(0, 1), (1, 2), (2, 4), (1, 4)], closed=("them", (1, 2, 4)))
LOSS_YOU, LOSS_THEM = checked(6, [(0, 3), (3, 5), (0, 5), (1, 4)], [(0, 2), (1, 3), (4, 5), (2, 4)],
                              closed=("you", (0, 3, 5)))
GANG_YOU, GANG_THEM = checked(6, [(0, 1), (2, 4), (3, 5)], [(0, 3), (1, 4), (2, 5), (1, 2)])
GANG_AFTER = checked(6, [(0, 1), (0, 5), (2, 3), (2, 4)], [(0, 3), (1, 4), (2, 5), (1, 2)])
GANG_MOVE, GANG_TO, GANG_ANSWER, GANG_LINE = (3, 5), (0, 5), (3, 2), (2, 1)
assert State(6, you=GANG_AFTER[0], them=GANG_AFTER[1]).triangles(GANG_AFTER[0]) == []


def lines_of(you, them, skip=()):
    out = [L(a, b, "them") for a, b in them if (a, b) not in skip]
    out += [L(a, b, "you") for a, b in you if (a, b) not in skip]
    return out


def spun(a, b, side, t):
    """A line t ms into its moment (None before it starts)."""
    if t < 0:
        return None
    k, sag, _ = line_at(t)
    return L(a, b, side, k=k, sag=sag)


def nod(v, stone_i, t):
    if 0 <= t:
        v["stone"].setdefault(stone_i, {})["scale"] = line_at(t)[2]


def caption(steps, T):
    """The step running at scene time T: (words, its own time)."""
    name, t0 = steps[0][1], steps[0][0]
    for at, words in steps:
        if T >= at:
            name, t0 = words, at
    return name, f"{max(0, T - t0):d} ms"


OPP = dict(opp="gnome", name="Gnome", label="Level 7", charms=1)


# ---------------------------------------------------------------------------
# Scenes. Each returns (html of the screen, caption) at scene time T.
# ---------------------------------------------------------------------------

def scene_line(mode, T, uid):
    """The player drags a line from stone 4 to stone 2; the gnome answers 0 to 1."""
    you0, them0 = list(BASE_YOU), list(BASE_THEM)
    down, lift, P0 = 100, 700, 700  # finger down, lift; the player's line starts at P0
    G0 = P0 + 900                    # the gnome's line: 900 ms of thinking
    v = view(6, lines=lines_of(you0, them0))
    over = ""
    if down <= T < lift:
        a, b = pt_at(240), pt_at(120)
        k = prog(T, down + 60, lift - 80, EASE_IN_OUT)
        fx, fy = lerp(a[0], b[0], k), lerp(a[1], b[1], k) + 6 * math.sin(math.pi * k)
        v["drag"] = (4, (fx, fy + 4))
        over = fingertip(fx, fy + 4)
    if T >= P0:
        v["lines"].append(spun(4, 2, "you", T - P0))
        nod(v, 2, T - P0)
    if T >= G0:
        v["lines"].append(spun(0, 1, "them", T - G0))
        nod(v, 1, T - G0)
    if P0 <= T < P0 + 300:
        over = fingertip(*pt_at(120))
    turn = "you" if T < P0 or T >= G0 else "them"
    t_turn = T - (G0 if T >= G0 else P0)
    f = dict(OPP, state=State(6, you=you0, them=them0), turn=turn, note="Your turn." if turn == "you" else "",
             turn_k=prog(t_turn, 0, LINE["turn"]) if T >= P0 else 1.0,
             free=8 - (T >= P0) - (T >= G0))
    cap = caption([(0, "Your turn: drag from stone to stone"), (P0, "Your line spins out · sfx_line, light buzz"),
                   (P0 + LINE["spin"], "It reaches the stone and sags"), (P0 + LINE["sag_peak_at"], "The sag settles"),
                   (P0 + LINE["settle"], "Settled. The gnome thinks"),
                   (G0, "The gnome's line · sfx_line at 85%, light buzz"),
                   (G0 + LINE["settle"], "Settled. Your turn")], T)
    return screen(mode, f, v, uid, over), cap


def scene_danger(mode, T, uid):
    """The player's line 3-5 makes two danger lines; they show on the next turn."""
    P0, G0 = 300, 1200
    D0 = G0 + LINE["settle"]
    you0 = [l for l in DANGER_YOU if l != (3, 5)]
    them0 = [l for l in DANGER_THEM if l != (0, 4)]
    v = view(6, lines=lines_of(you0, them0))
    over = fingertip(*pt_at(300)) if P0 - 200 <= T < P0 + 200 else ""
    if T >= P0:
        v["lines"].append(spun(3, 5, "you", T - P0))
        nod(v, 5, T - P0)
    if T >= G0:
        v["lines"].append(spun(0, 4, "them", T - G0))
        nod(v, 4, T - G0)
    mood, rot = None, 0.0
    if T >= D0:
        k, w = danger_at(T - D0)
        v["danger"] = [dict(a=a, b=b, k=k, w=w) for a, b in DANGER_LINES]
        mood, rot = "smug", rock(T, D0)
    turn = "you" if T < P0 or T >= D0 else "them"
    f = dict(OPP, state=State(6, you=DANGER_YOU, them=DANGER_THEM, danger=True), turn=turn, mood=mood,
             pic_rot=rot, note="A dashed line would close your own triangle." if T >= D0 else
             ("Your turn." if turn == "you" else ""), note_k=prog(T, D0, D0 + 300) if T >= D0 else 1.0,
             free=8 - (T >= P0) - (T >= G0), turn_k=1.0 if T < P0 else prog(T - (G0 if T >= G0 else P0), 0, 200))
    beats = [(D0 + DANGER["draw"] + k * DANGER["beat"], f"Beat {k + 1} of 3") for k in range(3)]
    cap = caption([(0, "Your turn"), (P0, "Your line 3-5"), (G0, "The gnome's line"),
                   (D0, "Danger lines draw in · sfx_danger, gnome smug")] + beats +
                  [(D0 + LENGTHS["danger"], "Still: nothing moves")], T)
    return screen(mode, f, v, uid, over), cap


def closed_view(t, tri_owner, tri, you, them, closing, uid=None):
    """The closed triangle t ms after its closing line starts."""
    a, b = closing
    side = tri_owner
    v = view(6, lines=lines_of(you, them, skip=[tuple(sorted(closing))]))
    v["lines"].append(spun(a, b, side, t) or L(a, b, side, k=0))
    nod(v, b, t)
    if t >= CLOSED["crack"][0]:
        v["closed"] = dict(owner=tri_owner, tri=tri, crack=prog(t, *CLOSED["crack"], linear),
                           crack_ink=prog(t, *CLOSED["crack_ink"], EASE_IN_OUT),
                           hatch=prog(t, *CLOSED["hatch"], linear), scribble=prog(t, *CLOSED["scribble"], linear))
    return v


def scene_closed(mode, T, uid):
    """The gnome's line 4 to 1 closes its triangle 1-2-4: the crack, hatching and scribble."""
    C0 = 400
    t = T - C0
    v = closed_view(t, "them", (1, 2, 4), TRI_YOU, TRI_THEM, (4, 1)) if T >= C0 else \
        view(6, lines=lines_of(TRI_YOU, TRI_THEM, skip=[(1, 4)]))
    face = CLOSED["face"]
    f = dict(OPP, state=State(6, you=TRI_YOU, them=TRI_THEM, closed=("them", (1, 2, 4))),
             turn="them" if t < face else None, mood="upset" if t >= face else None,
             pic_rot=rock(t, face), board_dx=shake_at(t) if T >= C0 else 0,
             note="The gnome closed a triangle. You win!" if t >= face else "",
             note_k=prog(t, face, face + 300) if t >= face else 1.0, free=8 if T >= C0 else 9)
    cap = caption([(0, "The gnome's turn"), (C0, "Its line spins · sfx_line at 85%"),
                   (C0 + CLOSED["crack"][0], "Closed: it cracks · strong buzz, the board shakes"),
                   (C0 + CLOSED["hatch"][0], "Hatched in its pale ink"),
                   (C0 + CLOSED["scribble"][0], "Scribbled over · sfx_scribble"),
                   (C0 + face, "The gnome is upset: the game is over")], T)
    return screen(mode, f, v, uid), cap


STAR_WORDS = [("Win", "you"), ("No charm", "you"), ("Warning off", None)]


def result_over(mode, t, won, uid):
    """The result card t ms into the end of the game."""
    c = LOOK[mode]
    top_rest, h = 470, 330
    k = prog(t, *END["card"], EASE_OUT)
    if k <= 0:
        return ""
    top = lerp(H + 10, top_rest, k)
    head = "You won!" if won else "You lost"
    sub = "The gnome closed a triangle." if won else "You closed a triangle."
    hk = prog(t, *END["head"], linear)
    out = [f'<div style="position: absolute; left: 0; top: {top - top_rest:.1f}px; width: {W}px; height: {H}px">',
           card_slab(mode, top_rest, h, uid),
           f'<div style="position: absolute; left: 0; right: 0; top: {top_rest + 24}px; text-align: center">'
           + write_in(head, hk, f"font-family: Fraunces, serif; font-weight: 600; font-size: 32px; line-height: 40px; "
                                f"color: {c['you'] if won else c['pencil']}") + '</div>',
           f'<div style="position: absolute; left: 0; right: 0; top: {top_rest + 66}px; text-align: center; '
           f'font-weight: 500; font-size: 16px; line-height: 24px">{sub}</div>']
    cells = []
    for i, (words, got) in enumerate(STAR_WORDS):
        got = got if won else None
        at = END["stars"] + i * END["star_gap"]
        u = t - at
        if got:
            land = prog(u, 0, END["star"], EASE_IN)
            sc, dy = lerp(1.15, 1.0, land), lerp(-10, 0, land)
            fill, edge, mark, show = c["you"], c["pencil"], c["paper"], u >= 0
        else:
            sc, dy, show = 1.0, 0.0, u >= 0
            fill, edge, mark = c["board"], c["graphite"], c["graphite"]
        art = bd.standing_stone_svg(44, fill, edge, lambda col: bd.star_mark(col, True), mark, 8 + i, f"{uid}s{i}", 1.8)
        if not got and u >= 0 and u < END["star"]:
            # A star not earned is drawn in outline.
            art = art.replace('stroke-linejoin="round"/>', f'stroke-linejoin="round" pathLength="1" '
                              f'stroke-dasharray="{prog(u, 0, END["star"], linear):.3f} 2"/>', 1)
        style = f"transform: translate(0, {dy:.1f}px) scale({sc:.3f}); " if got else ""
        cells.append(f'<div style="display: flex; flex-direction: column; align-items: center; gap: 2px; width: 96px">'
                     f'<div style="width: 44px; height: 44px; {style}{"" if show else "visibility: hidden"}">{art}</div>'
                     f'<div style="font-weight: 600; font-size: 13px; line-height: 18px; '
                     f'color: {c["pencil"] if got else c["graphite"]}">{words}</div></div>')
    out.append(f'<div style="position: absolute; left: 24px; right: 24px; top: {top_rest + 104}px; display: flex; '
               f'justify-content: space-between">{"".join(cells)}</div>')
    if won:
        out.append(slab_button(mode, 30, top_rest + 196, 120, 60, "Retry", "board", uid + "r", 62))
        out.append(slab_button(mode, 162, top_rest + 196, 168, 60, "Next", "them", uid + "n", 77))
    else:
        out.append(slab_button(mode, 30, top_rest + 196, 172, 60, "Why did I lose?", "board", uid + "w", 62))
        out.append(slab_button(mode, 214, top_rest + 196, 116, 60, "Retry", "them", uid + "n", 77))
    out.append("</div>")
    return "".join(out)


def scene_end(mode, T, uid, won=True):
    E0 = 300
    t = T - E0
    if won:
        v = closed_view(10_000, "them", (1, 2, 4), TRI_YOU, TRI_THEM, (4, 1))
        st, mood, note = State(6, you=TRI_YOU, them=TRI_THEM, closed=("them", (1, 2, 4))), "upset", \
            "The gnome closed a triangle. You win!"
    else:
        v = closed_view(10_000, "you", (0, 3, 5), LOSS_YOU, LOSS_THEM, (5, 0))
        st, mood, note = State(6, you=LOSS_YOU, them=LOSS_THEM, closed=("you", (0, 3, 5))), "happy", \
            "You closed a triangle."
    off = prog(t, 0, END["off"], EASE_IN)
    f = dict(OPP, state=st, turn=None, mood=mood, note=note, pause_dy=-80 * off, bar_dy=140 * off)
    stars = [(E0 + END["stars"] + i * END["star_gap"],
              f"Star {i + 1} drops in · sfx_star as it lands" if won and STAR_WORDS[i][1] else
              f"Star {i + 1} drawn in outline") for i in range(3)]
    cap = caption([(0, "The game is over"), (E0, "Pause and the charm bar leave"),
                   (E0 + END["card"][0], "The result card · " + ("sfx_win" if won else "sfx_lose")),
                   (E0 + END["head"][0], "The heading writes in")] + stars +
                  [(E0 + LENGTHS["end"], "Done: the buttons worked all along")], T)
    return screen(mode, f, v, uid, result_over(mode, t, won, uid)), cap


def wake_view(t):
    """The sixth stone waking on an empty board, t ms into the moment."""
    v = view(6)
    v["angles"] = [walk_angle(i, 5, 6, t) for i in range(5)] + [300.0]
    if t < WAKE["rise"][0]:
        v["hidden"] = {5}
    x, y = pt_at(300)
    foot = y + 0.9 * 12
    # Dust: six small Graphite specks thrown out round the spot, then gone.
    d0, d1, d2 = WAKE["dust"]
    if d0 <= t < d2:
        k = prog(t, d0, d1, EASE_OUT)
        shrink = 1 - prog(t, d1, d2, EASE_IN)
        for j in range(6):
            a = math.radians(-180 + 36 * j)
            r = 8 + 16 * k
            v["specks"].append(dict(x=x + r * math.cos(a), y=foot + 0.45 * r * math.sin(a) - 2,
                                    r=1.8 * shrink * (0.6 + 0.4 * k)))
    r0, r1, r2 = WAKE["rise"]
    if t >= r0:
        rise = 1.08 * prog(t, r0, r1, EASE_OUT) if t < r1 else lerp(1.08, 1.0, prog(t, r1, r2, EASE_IN_OUT))
        v["stone"][5] = dict(rise=rise, carve=prog(t, *WAKE["carve"], linear))
    if t >= WAKE["wake"]:
        glow = prog(t, WAKE["wake"], WAKE["wake"] + 150, EASE_OUT) * (1 - prog(t, *WAKE["rune_back"], EASE_IN_OUT))
        v["stone"][5]["glow"] = glow
        g0, g1 = WAKE["ring"]
        if t < g1:
            k = prog(t, g0, g1, EASE_OUT)
            v["rings"].append(dict(x=x, y=y, r=lerp(12, 36, k), w=lerp(2.0, 0.5, k)))
    # The other runes answer, clockwise from the new stone: 0, 1, 2, 3, 4.
    for j, i in enumerate([0, 1, 2, 3, 4]):
        a = WAKE["answer"] + j * WAKE["answer_gap"]
        if a <= t < a + WAKE["answer_len"]:
            v["stone"].setdefault(i, {})["glow"] = math.sin(math.pi * (t - a) / WAKE["answer_len"])
    return v


def scene_wake(mode, T, uid):
    W0 = 300
    t = T - W0
    if T < W0:
        v = view(5)
        st = State(5)
    else:
        v = wake_view(t)
        st = State(6)
    note = "Now someone always closes a triangle."
    nk = prog(t, *WAKE["note"], EASE_OUT)
    f = dict(opp="gnome", name="Gnome", label="Lesson 4", charms=0, state=st, turn="you" if nk > 0 else None,
             note=note if nk > 0 else "", note_k=nk if nk > 0 else 1.0, turn_k=nk,
             mood="surprised" if t >= WAKE["wake"] else None, pic_rot=rock(t, WAKE["wake"]))
    answers = WAKE["answer"]
    cap = caption([(0, "Lesson 4 opens: five stones"), (W0, "The stones walk round to make room"),
                   (W0 + WAKE["dust"][0], "Dust where the sixth will stand"),
                   (W0 + WAKE["rise"][0], "The sixth stone rises · sfx_wake (knock), light buzz"),
                   (W0 + WAKE["carve"][0], "Its rune is carved"),
                   (W0 + WAKE["wake"], "It wakes · sfx_wake (chime), medium buzz"),
                   (W0 + answers, "The other runes answer"),
                   (W0 + WAKE["note"][0], "The note"), (W0 + WAKE["note"][1], "Done: the first real game")], T)
    return screen(mode, f, v, uid), cap


def preview_over(mode, t_in, t_out, target, press, uid):
    """The charm preview, the core's: a stone card over the note and the charm bar."""
    c = LOOK[mode]
    k = prog(t_in, 0, 300, EASE_OUT) * (1 - prog(t_out, 0, 200, EASE_IN))
    if k <= 0:
        return ""
    top_rest, h = 600, 200
    dy = lerp(H + 10 - top_rest, 0, k)
    words = "Snip this line?" if target else "Snip: pick one of your lines."
    return (f'<div style="position: absolute; left: 0; top: {dy:.1f}px; width: {W}px; height: {H}px">'
            + card_slab(mode, top_rest, h, uid + "pv", 43)
            + f'<div style="position: absolute; left: 0; right: 0; top: {top_rest + 26}px; text-align: center; '
              f'font-family: Fraunces, serif; font-weight: 600; font-size: 24px; line-height: 32px">Snip</div>'
            + f'<div style="position: absolute; left: 0; right: 0; top: {top_rest + 62}px; text-align: center; '
              f'font-weight: 500; font-size: 16px; line-height: 24px">{words}</div>'
            + slab_button(mode, 30, top_rest + 104, 120, 60, "Cancel", "board", uid + "pc", 61)
            + slab_button(mode, 162, top_rest + 104, 168, 60, "Snip it", "them" if target else "board", uid + "ps",
                          78, ink=None if target else c["graphite"], press=press)
            + '</div>')


def charm_press(t, down, up):
    """How far a slab has sunk: down in 50 ms, up in 120 ms once let go."""
    if t < down:
        return 0.0
    if t < up:
        return prog(t, down, down + SLAB["sink"], EASE_OUT)
    return 1 - prog(t, up, up + SLAB["rise"], EASE_OUT)


def scene_snip(mode, T, uid):
    """The player snips their own line 3-5; its two danger lines go with it."""
    BTN = (300, 400)        # the charm button pressed and let go
    PICK = 1000             # the line tapped in the preview
    OK = (1500, 1600)       # Snip it pressed and let go: the snip's 0 is the release
    S0 = OK[1]
    t = T - S0
    you0, them0 = DANGER_YOU, DANGER_THEM
    v = view(6, lines=lines_of(you0, them0, skip=[(3, 5)]))
    # A charm is the player's move: at Confirm the danger lines go and the turn passes.
    v["danger"] = [dict(a=a, b=b) for a, b in DANGER_LINES] if t < 0 else []
    if t < SNIP["cut"]:
        v["lines"].append(L(3, 5, "you"))
    else:
        h = 0.5 * (1 - prog(t, *SNIP["pull"], EASE_IN))
        v["lines"].append(L(3, 5, "you", half=h, sag=lerp(SAG, 2 * SAG, prog(t, *SNIP["pull"], EASE_IN))))
    if T >= PICK and t < 0:
        v["marks"].append(dict(kind="loop", a=3, b=5, k=prog(T, PICK, PICK + 150), ink="graphite", dashed=True))
    if t >= 0:
        v["cuts"].append(dict(a=3, b=5, k=prog(t, 0, SNIP["cut"], EASE_OUT) * (1 - prog(t, *SNIP["x_out"], EASE_IN))))
    over = ""
    if BTN[0] - 100 <= T < BTN[1] + 150:
        over += fingertip(180, 728, board=False)
    if PICK - 100 <= T < PICK + 200:
        over += fingertip(*tmid(pt_at(180), pt_at(300), SAG)[0])
    if OK[0] - 100 <= T < OK[1] + 150:
        over += fingertip(246, 734, board=False)
    over += preview_over(mode, T - BTN[1], t if t >= 0 else -1, T >= PICK, charm_press(T, *OK), uid)
    spent = prog(t, 0, CHARM["count"]) if t >= 0 else 0.0
    f = dict(OPP, state=State(6, you=you0, them=them0, danger=True), turn="them" if t >= 0 else "you",
             turn_k=prog(t, 0, LINE["turn"]) if t >= 0 else 1.0,
             note="" if t >= 0 else "A dashed line would close your own triangle.", count=0 if t >= 0 else 1,
             count_k=bump(t, 0, CHARM["count"], CHARM["count_peak"]) if t >= 0 else 1.0, spent=spent,
             press=charm_press(T, *BTN), mood="surprised" if t >= 0 else None, pic_rot=rock(t, 0),
             free=6 + (t >= SNIP["pull"][1]))
    cap = caption([(0, "No good line: the player picks the charm"),
                   (BTN[0], "The charm slab sinks onto its foot"), (BTN[1], "Let go: it rises, the preview opens"),
                   (PICK, "The line to snip is picked"), (OK[0], "Snip it"),
                   (S0, "Snip · sfx_snip, light buzz, gnome surprised"),
                   (S0 + SNIP["cut"], "The thread pulls back into both stones"),
                   (S0 + SNIP["pull"][1], "The path is free"),
                   (S0 + SNIP["x_out"][1], "Done: the charm was your move; the gnome's turn")], T)
    return screen(mode, f, v, uid, over), cap


def gnome_move(ln_from, ln_to, t, side):
    """A line moved by the Gnome: it tightens, hops on an arc to its new path, and sags."""
    (a, b), (c_, d) = ln_from, ln_to
    if a == d or b == c_:
        c_, d = d, c_  # an end on a stone both paths share stays there; the other swings
    pa, pb, pc, pd = pt_at(a * 60), pt_at(b * 60), pt_at(c_ * 60), pt_at(d * 60)
    if t < GNOME["tight"]:
        return L(a, b, side, sag=lerp(SAG, 0, prog(t, 0, GNOME["tight"], EASE_OUT)))
    if t < GNOME["hop"][1]:
        k = prog(t, *GNOME["hop"], EASE_IN_OUT)
        lift = GNOME["arc"] * math.sin(math.pi * k)
        p = (lerp(pa[0], pc[0], k), lerp(pa[1], pc[1], k) - lift)
        q = (lerp(pb[0], pd[0], k), lerp(pb[1], pd[1], k) - lift)
        return L(c_, d, side, sag=0, pa=p, pb=q)
    s0, s1 = GNOME["sag"]
    sag = LINE["sag_peak"] * prog(t, s0, s1, EASE_OUT) if t < s1 else \
        lerp(LINE["sag_peak"], SAG, prog(t, s1, GNOME["settle"], EASE_IN_OUT))
    return L(c_, d, side, sag=sag)


def scene_trick(mode, T, uid):
    """The Gnome Gang (World 3's boss) announces it will move the player's line
    3-5 to the path 0-5; the player answers 2-3; the gang moves the line."""
    B0 = 200                         # the gang's line 1-5
    A0 = B0 + LINE["settle"]         # its announcement
    P0 = 2000                        # the player's answer, 0-1
    X0 = P0 + 900                    # the trick, after the gang's thinking time
    you0 = [l for l in GANG_YOU]
    them0 = [l for l in GANG_THEM if l != tuple(sorted(GANG_LINE))]
    v = view(6, lines=lines_of([l for l in you0 if l != GANG_MOVE], them0))
    if T >= B0:
        v["lines"].append(spun(*GANG_LINE, "them", T - B0))
        nod(v, GANG_LINE[1], T - B0)
    if T >= P0:
        v["lines"].append(spun(*GANG_ANSWER, "you", T - P0))
        nod(v, GANG_ANSWER[1], T - P0)
    t = T - X0
    v["lines"].append(gnome_move(GANG_MOVE, GANG_TO, t, "you") if t >= 0 else L(*GANG_MOVE, "you"))
    if T >= A0:
        mk = prog(T - A0, *ANNOUNCE["mark"], EASE_IN_OUT)
        out = prog(t, 0, TRICK["mark_out"], EASE_IN) if t >= 0 else 0.0
        if out < 1:
            v["marks"] += [dict(kind="loop", a=GANG_MOVE[0], b=GANG_MOVE[1], k=mk, out=out),
                           dict(kind="path", a=GANG_TO[0], b=GANG_TO[1], k=mk, out=out)]
    over = fingertip(*pt_at(60 * GANG_ANSWER[1])) if P0 - 200 <= T < P0 + 200 else ""
    a_note = "The Gnome Gang will move this line."
    nk = prog(T - A0, *ANNOUNCE["note"], EASE_OUT) * (1 - (prog(t, 0, TRICK["note_out"], EASE_IN) if t >= 0 else 0))
    mood = "smug" if T >= A0 else None
    rot = rock(T, A0) + (rock(t, 0) if t >= 0 else 0)
    if t >= 0:
        mood = "happy"
    turn = "them" if (B0 <= T < A0 + 400) or (P0 <= T) else "you"
    if T >= X0 + GNOME["settle"]:
        turn = "you"
    free = 9 - (T >= B0) - (T >= P0)
    f = dict(opp="gang", name="Gnome Gang", label="Level 15: boss", round=1, charms=1, charm="Snip",
             state=State(6, you=GANG_AFTER[0], them=GANG_AFTER[1]), turn=turn, mood=mood, pic_rot=rot,
             note=a_note if nk > 0 else ("Your turn." if turn == "you" else ""), note_k=nk if nk > 0 else 1.0,
             free=free)
    cap = caption([(0, "The Gnome Gang's turn"), (B0, "Its line"),
                   (A0, "It announces its trick · sfx_boss_turn"),
                   (A0 + ANNOUNCE["note"][1], "The mark stays still: your turn to answer"),
                   (P0, "Your answer leaves the mark whole"), (P0 + LINE["settle"], "The gang thinks"),
                   (X0, "The trick: the mark goes, the line tightens"),
                   (X0 + GNOME["hop"][0], "It hops to the marked path"),
                   (X0 + GNOME["sound"], "· sfx_gnome: its second note lands with the line"),
                   (X0 + GNOME["hop"][1], "It sags and settles · light buzz"),
                   (X0 + GNOME["settle"], "Your turn")], T)
    return screen(mode, f, v, uid, over), cap


# name: (draw, length, crop (x, y, w, h) in screen dp)
FULL = (0, 0, W, H)
TOP = (0, 14, W, 640)
SCENES = {
    "line": (scene_line, 2900, TOP),
    "danger": (scene_danger, 7000, TOP),
    "closed": (scene_closed, 2100, TOP),
    "end-win": (lambda m, T, u: scene_end(m, T, u, True), 2900, FULL),
    "end-loss": (lambda m, T, u: scene_end(m, T, u, False), 2600, FULL),
    "wake": (scene_wake, 3300, TOP),
    "snip": (scene_snip, 2600, (0, 60, W, 740)),
    "trick": (scene_trick, 4300, TOP),
}

# Key frames of the signature moments, cropped to the board: (scene time, label).
BOARD_CROP = (16, BOARD_TOP - 4, 328, 316)
STRIPS = {
    "line": ("line", [(700, "0 ms"), (810, "110 ms"), (920, "220 ms"), (1000, "300 ms"), (1100, "400 ms"),
                      (1300, "600 ms")]),
    "closed": ("closed", [(620, "220 ms"), (720, "320 ms"), (820, "420 ms"), (1000, "600 ms"), (1250, "850 ms"),
                          (1500, "1100 ms")]),
    "wake": ("wake", [(300, "0 ms"), (700, "400 ms"), (900, "600 ms"), (1300, "1000 ms"), (1650, "1350 ms"),
                      (1950, "1650 ms"), (2700, "2400 ms")]),
}


# ---------------------------------------------------------------------------
# Rendering: Chrome draws tiled sheets of frames, ffmpeg cuts them up.
# ---------------------------------------------------------------------------

@functools.cache
def fonts_css():
    """../fonts/fonts.css with each font file written into it, so every sheet draws
    with the same font files. Google Fonts serves Figtree from more than one file,
    and each gave slightly different letters (D-08)."""
    with open(FONTS_CSS) as fh:
        css = fh.read()

    def inline(m):
        with open(os.path.join(os.path.dirname(FONTS_CSS), m.group(1)), "rb") as fh:
            return f"url(data:font/woff2;base64,{base64.b64encode(fh.read()).decode()})"
    return re.sub(r"url\(([^):]+\.woff2)\)", inline, css)


def page(body, title):
    return (f'<!doctype html><html lang="en"><head><meta charset="utf-8"><title>{html.escape(title)}</title>'
            f'<style>{fonts_css()}body{{margin:0}}</style></head>'
            f'<body>{body}</body></html>')


def cell(frame, crop, cap=None, label=None):
    x, y, w, h = crop
    top = ""
    if cap is not None:
        top = (f'<div style="height: {CAP}px; box-sizing: border-box; padding: 0 10px; display: flex; '
               f'align-items: center; justify-content: space-between; gap: 8px; background: #2B2620; color: #F5ECDA; '
               f'font-family: Figtree, sans-serif; font-weight: 700; font-size: 12.5px; white-space: nowrap; '
               f'overflow: hidden"><span style="overflow: hidden; text-overflow: ellipsis">{html.escape(cap[0])}</span>'
               f'<span style="font-feature-settings: \'tnum\'">{cap[1]}</span></div>')
    lab = ""
    if label is not None:
        lab = (f'<div style="height: 24px; display: flex; align-items: center; justify-content: center; '
               f'font-family: Figtree, sans-serif; font-weight: 800; font-size: 14px; color: #2B2620; '
               f'background: #FFFFFF">{html.escape(label)}</div>')
    return (f'<div style="width: {w}px; overflow: hidden; flex-shrink: 0">{top}'
            f'<div style="position: relative; width: {w}px; height: {h}px; overflow: hidden">'
            f'<div style="position: absolute; left: {-x}px; top: {-y}px">{frame}</div></div>{lab}</div>')


def shoot(cells, cols, cell_w, cell_h, out, scale, gap=0, bg="#FFFFFF"):
    rows = math.ceil(len(cells) / cols)
    width, height = cols * cell_w + (cols - 1) * gap, rows * cell_h + (rows - 1) * gap
    body = (f'<div style="display: grid; grid-template-columns: repeat({cols}, {cell_w}px); gap: {gap}px; '
            f'background: {bg}; width: {width}px">{"".join(cells)}</div>')
    with tempfile.TemporaryDirectory() as tmp:
        src = os.path.join(tmp, "sheet.html")
        with open(src, "w") as fh:
            fh.write(page(body, "Motion sheet"))
        for attempt in range(3):  # Chrome now and then hangs on a sheet; a fresh start draws it
            try:
                subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars",
                                f"--user-data-dir={os.path.join(tmp, f'profile{attempt}')}",
                                f"--force-device-scale-factor={scale}", f"--window-size={width},{height}",
                                "--virtual-time-budget=20000", f"--screenshot={out}", "file://" + src],
                               check=True, capture_output=True, timeout=120)
                break
            except subprocess.TimeoutExpired:
                if attempt == 2:
                    raise


def make_gif(name, mode, workdir):
    draw, length, crop = SCENES[name]
    x, y, w, h = crop
    times = list(range(0, length, STEP))
    cells = []
    for i, T in enumerate(times):
        frame, cap = draw(mode, T, f"{name[:2]}{mode[0]}{i}")
        cells.append(cell(frame, crop, cap))
    ch = h + CAP
    cols = max(1, int(SHEET_PX / SHEET_SCALE // w))
    rows = max(1, int(SHEET_PX / SHEET_SCALE // ch))
    per = cols * rows
    frames_dir = os.path.join(workdir, f"{name}-{mode}")
    os.makedirs(frames_dir, exist_ok=True)
    jobs = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        for s in range(0, len(cells), per):
            chunk = cells[s:s + per]
            chunk = chunk + [chunk[-1]] * (per - len(chunk))
            sheet = os.path.join(workdir, f"{name}-{mode}-sheet{s // per}.png")
            jobs.append((pool.submit(shoot, chunk, cols, w, ch, sheet, SHEET_SCALE), sheet, s))
        for job, sheet, s in jobs:
            job.result()
            subprocess.run([FFMPEG, "-v", "error", "-y", "-i", sheet, "-vf", f"untile={cols}x{rows}",
                            "-start_number", str(s), os.path.join(frames_dir, "f%05d.png")], check=True)
    for k in range(len(times), math.ceil(len(times) / per) * per):
        os.remove(os.path.join(frames_dir, f"f{k:05d}.png"))
    out = os.path.join(HERE, f"{name}-{mode}.gif")
    subprocess.run([FFMPEG, "-v", "error", "-y", "-framerate", str(FPS), "-i", os.path.join(frames_dir, "f%05d.png"),
                    "-vf", f"scale={round(w * GIF_SCALE)}:-1:flags=lanczos,split[a][b];"
                           f"[a]palettegen=max_colors=96:stats_mode=full[p];[b][p]paletteuse=dither=none:diff_mode=rectangle",
                    "-loop", "0", out], check=True)
    print(os.path.relpath(out), os.path.getsize(out) // 1024, "KB")


def make_strip(name, mode="light"):
    scene, keys = STRIPS[name]
    draw = SCENES[scene][0]
    x, y, w, h = BOARD_CROP
    cells = [cell(draw(mode, T, f"s{name[:2]}{i}")[0], BOARD_CROP, label=label) for i, (T, label) in enumerate(keys)]
    out = os.path.join(HERE, f"strip-{name}.png")
    shoot(cells, len(cells), w, h + 24, out, 1, gap=6, bg="#D9CDB3")
    print(os.path.relpath(out), os.path.getsize(out) // 1024, "KB")


# ---------------------------------------------------------------------------
# Checks: every moment stops within 5 s, the series' rule.
# ---------------------------------------------------------------------------

def check():
    for name, length in LENGTHS.items():
        assert length <= 5000, f"{name} moves for {length} ms"
    assert LENGTHS["closed"] <= 1500, "a closed triangle must play out in under 1.5 s"
    assert COMPUTER["wait_min"] >= LINE["settle"], "the computer's line waits for the player's to settle"
    # The danger pulses stop after three beats.
    assert danger_at(LENGTHS["danger"] + 1)[1] == 3.0
    # The Gnome's sound: its second note (80 ms in) lands with the line.
    assert GNOME["sound"] + 80 == GNOME["hop"][1]


def table():
    rows = [("A line spun like thread", "the line is confirmed: the finger lifts, or the second tap", LENGTHS["line"]),
            ("The computer's line", f"{COMPUTER['wait_min']} to {COMPUTER['think_max']} ms after the player's line",
             LENGTHS["line"]),
            ("Danger lines", "the player's turn begins with a new danger line", LENGTHS["danger"]),
            ("A closed triangle", "the closing line is confirmed", LENGTHS["closed"]),
            ("End of a game", "the closed triangle has played out", LENGTHS["end"]),
            ("The sixth stone wakes", "lesson 4 opens; World 8's boss, before rounds 2 and 3", LENGTHS["wake"]),
            ("Snip", "Confirm", LENGTHS["snip"]), ("Firefly", "Confirm", LENGTHS["firefly"]),
            ("Gnome", "Confirm", LENGTHS["gnome"]), ("Magpie", "Confirm", LENGTHS["magpie"]),
            ("A boss announces its trick", "the boss's line has settled", LENGTHS["announce"])]
    for r in rows:
        print(f"| {r[0]} | {r[1]} | {r[2]:,} ms |")


def main():
    check()
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--table" in sys.argv:
        table()
        return
    only = set(args)
    with tempfile.TemporaryDirectory() as work:
        for name in STRIPS:
            if not only or name in only:
                make_strip(name)
        for name in SCENES:
            if not only or name in only:
                for mode in ("light", "dark"):
                    make_gif(name, mode, work)


if __name__ == "__main__":
    main()
