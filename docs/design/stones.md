# Rune stones

The board's points are small rune stones, not plain circles, so the board matches the game's
name. This page holds three drafts of the stone (task D-05), the 7 rune marks they carry, and the
Pebble drawn beside them so it can't be taken for a point. All of it is drawn in code in the
Moss and Ember look ([decision 0003](../decisions/0003-look-moss-and-ember.md)). The owner chose
**B, the standing stone** ([The chosen stone](#the-chosen-stone)); D-01 draws the board with it.

## What every stone has

- **An outline in Pencil**, rounded and a little uneven, filled with the Board colour.
- **A rune carved inside**, in Pencil. Point *i* always carries rune *i*, on every board size, so
  a 5-point board uses the first five runes and a 7-point board all seven.
- **An outline from a seed.** Point *i* uses seed *i* + 1, so a stone looks the same on every
  frame, every phone and every game ([How an outline is made](#how-an-outline-is-made)).
- **A halo in the Board colour**, 2.5 dp wide round the outline. Lines stop at the halo, so a
  stone never touches a line. That matters because Pencil and Moss are nearly the same darkness
  on the light board (1.00:1).
- **The same size on every phone.** A stone is about 26 dp wide on a 360 dp and on a 320 dp
  phone; only the board shrinks. On the 48 dp level card a stone is 12 dp wide.

## The three drafts

Each image shows a 7-point board on a 360 dp phone at 1 px per dp, light and then dark: three
Ember lines, three Moss lines and a pebble on the path between points 2 and 6. Below the board are
the 7 stones at twice their size, then the pebble between two stones, all at twice their size.

### A. River stone

A smooth, flat stone from a stream bed: a little wider than tall, gently uneven all round, one
clean outline. The simplest of the three and the quietest on the board.

<img src="stones/river.svg" alt="Draft A, light and dark: points drawn as smooth, slightly uneven round stones with a rune inside, and a small hatched pebble with moss on a dotted path" width="736">

### B. Standing stone

An upright stone with a flat foot, taller than wide and leaning a little, like a stone set up in
a field with a rune cut into it. The most "rune stone" of the three, and the easiest to tell
from the flat, wide pebble.

<img src="stones/standing.svg" alt="Draft B, light and dark: points drawn as upright stones with flat feet and a rune inside, and a small hatched pebble with moss on a dotted path" width="736">

### C. Sketched stone

Draft A's shape drawn as a quick pencil sketch: the outline goes round twice without quite
meeting itself, with a few hatch strokes of shade inside the lower right edge in Graphite. The
most hand-drawn of the three. Its shade is a hatch, like the pebble's, so here the pebble relies
on its size, its moss and its place on the path. On the 48 dp level card the stone keeps a single
plain outline, because the double outline turns to a smudge at that size.

<img src="stones/sketched.svg" alt="Draft C, light and dark: points drawn as sketchy stones with a double outline and hatched shade at the lower right, and a small hatched pebble with moss on a dotted path" width="736">

## The 7 rune marks

Seven short pen paths, drawn in code. They are shapes from the forest, not writing: none is a
letter of any alphabet (Latin, Greek, Cyrillic, the old runes, Ogham, Hebrew, Arabic), none is a
digit, none is a religious or national sign, and **none holds a triangle**, because closing a
triangle is how a player loses.

<img src="stones/runes.svg" alt="The 7 rune marks, light and dark: a sprig, a snail-shell spiral, a flying bird, a leaf, a four-pointed sparkle, a mushroom and a stream of two waves" width="528">

| Point | Rune | What it is |
| --- | --- | --- |
| 0 | Sprig | An upright stem with two leaves on opposite sides |
| 1 | Snail | A spiral, one and a half turns, like a snail's shell |
| 2 | Bird | A bird in flight, two arches meeting in the middle |
| 3 | Leaf | One leaf on a short stalk, leaning, with half its middle vein |
| 4 | Sparkle | A four-pointed star with curved sides |
| 5 | Mushroom | A round cap with a flat underside, on a short stem |
| 6 | Stream | Two small waves, one above the other |

Each mark is a path in a 12 by 12 box round its centre, y pointing down, drawn for a stone of
size 12 (the `RUNES` list in [`stones/draw.py`](stones/draw.py) holds the exact paths). In the app
each becomes one `Path` scaled with the stone; the stroke is 1.6 dp on a phone, with round ends
and joins. The runes sit 5% smaller in the standing stone, which is narrower.

## The Pebble

A pebble is a free line blocked so nobody can draw it ([Special lines](../start-here.md#special-lines)).
It is drawn so it can't be taken for a point:

- **Smaller and flatter:** about 55% of a stone's size, and wider than tall.
- **On the path, not at a corner:** it sits in the middle of the blocked line, and the line itself
  shows as a dotted Graphite path, like the board's dotted guide. A fogged line, by contrast, is a
  solid grey line drawn twice ([`board.md`](board.md)).
- **Hatched all over, in Graphite,** never Pencil, and with no rune.
- **A tuft of moss on top,** in Moss pale with a Graphite edge, matching the pebble on the charm
  sheet ([`illustrations.md`](illustrations.md)). The tuft is only decoration: it is quiet against
  the board (1.56:1 light, 1.36:1 dark), and the pebble reads by its Graphite outline.

The moss is pale on purpose. Moss is the computer's ink, and the Pebble belongs to nobody (the
player can drop one with the Pebble charm), so the pebble carries no side's ink.

## Checks

### Contrast

Ratios use the WCAG 2 formula, cut (not rounded) to two decimals, as on [`looks.md`](looks.md).
Target for points, marks and lines: at least 3:1. "Quiet" pairs are meant to be low and have no
target.

| What | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Stone outline and rune | Pencil on board | 3 | 12.77 | 13.20 |
| Stone at a hatched corner | Pencil on Ember pale | 3 | 8.12 | 9.69 |
| Stone at a hatched corner | Pencil on Moss pale | 3 | 8.18 | 9.70 |
| Sketched stone's shade | Graphite on board | 3 | 6.50 | 6.44 |
| Pebble outline, hatching, path | Graphite on board | 3 | 6.50 | 6.44 |
| Pebble path across hatching | Graphite on Ember pale | 3 | 4.13 | 4.73 |
| Pebble path across hatching | Graphite on Moss pale | 3 | 4.16 | 4.73 |
| Pebble's moss tuft (quiet) | Moss pale on board | – | 1.56 | 1.36 |
| Where a line meets a stone (quiet; the halo parts them) | Pencil on Moss | – | 1.00 | 2.67 |
| Where a line meets a stone (quiet; the halo parts them) | Pencil on Ember | – | 2.39 | 1.24 |

Every pair with a target meets it, in every draft: the stones and the pebble are drawn only in
Pencil, Graphite, Board and Moss pale, so the three drafts share these numbers.

### Sizes

Every draft on the smallest phone (320 dp wide, 7 points), then on the 48 dp level card at 1 px
per dp and enlarged three times; light on the left, dark on the right. Rows: A, B, C.

<img src="stones/sizes.svg" alt="Drafts A, B and C on a 320 dp phone and on a 48 dp level card, at actual size and enlarged three times, light and dark" width="736">

| Where | Stone width | Rune height | Rune stroke | Smallest gap in a rune | Gap at 2x | Gap at 2.625x | Space between stones (about) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 360 dp phone | 26 dp | 12.0 dp | 1.6 dp | 1.73 dp | 3.5 px | 4.5 px | 74 dp |
| 320 dp phone | 26 dp | 12.0 dp | 1.6 dp | 1.73 dp | 3.5 px | 4.5 px | 63 dp |
| 48 dp level card | 12 dp | 5.5 dp | 0.9 dp | 0.63 dp | 1.3 px | 1.6 px | 3 dp |

The smallest gap in a rune is the space between the snail's turns, after the stroke's width.
"2x" and "2.625x" are pixels per dp on a plain phone and on a common one.

- **On a phone, 320 dp and up,** every rune reads: its gaps are 3 px or more, and the stones stand
  far apart.
- **On the 48 dp level card** the runes still read on a 2.625x screen, checked on a picture drawn
  at that density, but only just: the snail's gap is under 2 px. The stones then fill most of the
  board and cover most of the lines. If D-01 finds the card too busy, the card can draw the stones
  smaller and without runes, since the card only has to show the board's shape.

## How an outline is made

So the app can repeat each stone exactly:

1. **Random numbers:** a 32-bit linear congruential generator, `s = s × 1664525 + 1013904223`
   (mod 2³²), each value `s / 2³²`. The seed is mixed once (`s = seed × 2654435761 + 0x9E3779B9`,
   mod 2³²) and two values are thrown away. Point *i* uses seed *i* + 1.
2. **Bumps:** three gentle waves round the outline, `k(t) = 1 + a₂ cos(2t + p₂) + a₃ cos(3t + p₃)
   + a₅ cos(5t + p₅)`, with `a₂` from 0.05 to 0.10, `a₃` from 0.02 to 0.05, `a₅` from 0.01 to
   0.025, and each phase from 0 to 2π, taken from the generator in that order.
3. **Points:** 12 points round the circle, `t = 2πj / 12`.
   - River stone (A, C): `(1.08 r k(t) cos t, 0.92 r k(t) sin t)`.
   - Standing stone (B): the bumps at 60% strength, `(0.84 r k(t) cos t, 1.12 r k(t) sin t)`, every
     y cut at 0.8 × 1.12 r to make the flat foot, then the whole outline turned by a lean of up to
     6° either way (the generator's next value).
   - Sketched stone (C): a second pass from seed *i* + 101 at 1.04 r, started three points round,
     drawn thinner on top of the first.
4. **Curve:** a closed Catmull-Rom curve through the 12 points, as 12 cubic Béziers.

`r` is the stone's size: 12 dp on a phone, 5.5 dp on the level card. The pebble uses the same
steps with seed 7, the bumps at 80% strength and `(1.25 r k(t) cos t, 0.8 r k(t) sin t)`, where
`r` is 55% of a stone's size.

## The chosen stone

**B, the standing stone.** It reads most like a rune stone, and its upright shape is the easiest
to tell from the flat, wide pebble. D-01 and the app draw it as follows.

| | Phone (360 and 320 dp) | 48 dp level card |
| --- | --- | --- |
| Size `r` | 12 dp | 4.5 dp |
| Stone, wide by tall | about 20 by 24 dp | about 8 by 9 dp |
| Outline, Pencil | 2 dp | 1 dp |
| Rune, Pencil | 11.4 dp box, 1.6 dp stroke | none |
| Halo, Board colour | 2.5 dp | 1 dp |
| Space between stones, 7 points | at least 66 dp | about 8 dp |
| Pebble | about 16 by 10 dp, 1.5 dp outline | about 6 by 4 dp, 0.8 dp outline |

- **Shape:** the standing stone's steps in [How an outline is made](#how-an-outline-is-made), seed
  *i* + 1 for point *i*. Each stone leans its own way, by up to 6°.
- **Fill** in the Board colour; **outline and rune** in Pencil; lines stop at the halo.
- **Runes:** point *i* carries rune *i* ([The 7 rune marks](#the-7-rune-marks)), 5% smaller than
  in the round drafts, centred in the stone.
- **The Pebble** is as in [The Pebble](#the-pebble), the same with every stone.
- **On the level card** the stones are smaller and carry no rune: at 48 dp the runes read only
  just ([Sizes](#sizes)) and the stones cover the lines. The card only has to show the board's
  shape ([`board.md`](board.md#the-level-card)).

## Redrawing

[`stones/draw.py`](stones/draw.py) draws every image on this page and prints both tables. Run
`python3 docs/design/stones/draw.py` from the repository root; it needs only Python 3, and takes
the look's colours and the contrast maths from [`looks/draw.py`](looks/draw.py).
