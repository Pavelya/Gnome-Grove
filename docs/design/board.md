# The board

How Sixth Stone draws its board, its pieces and the frame around them, in the Moss and Ember look
([decision 0003](../decisions/0003-look-moss-and-ember.md)) with the standing stones of
[`stones.md`](stones.md). This page is the launch look's board theme: the sizes, the drawing rules
and the colour roles that the board view (A-01) is built from.

The frames are on the canvas, **[Sixth Stone canvas](https://claude.ai/artifact/HbQgPG4MLBjmnZMeq9dx11)**:
light on the first row, dark below, the measurements on a tall sheet at the right end.

| Frame | What it shows |
| --- | --- |
| An empty board, 5, 6 and 7 points | The start of a game; the stones keep their size, only the space between them changes |
| A game in play | Both inks on 6 points, the player dragging a line from a stone |
| Danger lines | Two free lines that would close the player's triangle, dashed in Ember |
| A closed triangle, twice | The gnome's (Moss) and the player's (Ember): hatched, scribbled over, cracked |
| Fogged lines | Bog Wisp's level 15 (World 2), with the boss across the board and three of its lines in fog |
| A pebble on a path | A pebble on 2-5, its path dotted |
| A 320 dp phone | The game in play on the smallest phone |
| The level card | The card over the map, with the board at 48 dp |
| The level card's board, close up | The card's board at actual size and four times, without runes and with them |

The gnome and Bog Wisp on the frames are stand-ins drawn in code. The real pictures come from the
picture sheets ([`illustrations.md`](illustrations.md)) after the design gate (D-04). The frame
around the board (top row, the opponent's place, the player's row, the charm bar, the level card)
is the series' core board view and screens: it is drawn only to place the board and check that it
fits.

Every board on the canvas is a real position. The script that draws it checks that only the
triangle shown as closed is closed, and finds the danger lines itself.

<img src="board/boards.svg" alt="Every board state on a 360 dp phone, light above and dark below: empty boards on 5, 6 and 7 points, a game in play with a line being dragged, two dashed danger lines, the gnome's and the player's closed triangles, fogged lines and a pebble" width="736">

## Sizes

Everything in dp. The board shrinks with the phone; the stones don't.

<img src="board/sizes.svg" alt="A 6-point board on a 360 dp phone with its measurements marked: board 300 dp across, stones on a circle of radius 118 dp, 118 dp between neighbouring stones, a 72 dp touch circle round each stone" width="360">

| | 360 dp phone | 320 dp phone | 48 dp level card |
| --- | --- | --- | --- |
| Board disc, across | 300 dp | 266 dp | 48 dp |
| Board to the screen's edge | 30 dp | 27 dp | – |
| Stones' circle, radius | 118 dp | 105 dp | 18 dp |
| Neighbouring stones, centre to centre, 5 points | 139 dp | 123 dp | 21.2 dp |
| Neighbouring stones, centre to centre, 6 points | 118 dp | 105 dp | 18.0 dp |
| Neighbouring stones, centre to centre, 7 points | 102 dp | 91 dp | 15.6 dp |
| Stone, wide by tall (at most) | 21 by 25 dp | 21 by 25 dp | 7.8 by 9 dp |
| Stone size r | 12 dp | 12 dp | 4.5 dp |
| Stone outline, Pencil | 2 dp | 2 dp | 1 dp |
| Rune, Pencil | 11.4 dp box, 1.6 dp stroke | 11.4 dp box, 1.6 dp stroke | none |
| Halo round a stone, Board colour | 2.5 dp | 2.5 dp | 1 dp |
| Touch circle round a stone | 72 dp | 72 dp | – |
| Closest touch circles, 7 points: space between | 30 dp | 19 dp | – |
| Board edge, Pencil | 1.5 dp | 1.5 dp | 0.75 dp |
| Dotted guide, Graphite | 0.8 dp, dots every 6 dp, 6 dp inside the edge | the same | none |
| Line (thread), side's ink | 3 dp, round ends, sag 3.5% of its length | the same | 1.2 dp |
| Danger line, Ember | 3 dp, dashes 8 dp, gaps 6 dp, flat ends | the same | not shown |
| Fogged line, Graphite | two 1.2 dp strokes, 1.6 dp apart | the same | two 0.6 dp strokes |
| Line being dragged, Graphite | 1.5 dp, straight, stone to finger | the same | – |
| Closed triangle: hatch, owner's pale ink | 1.2 dp every 5 dp, at 45° | the same | the same |
| Closed triangle: scribble, owner's ink | 1.6 dp, rows 11 dp apart | the same | the same |
| Closed triangle: crack, Board colour | 2.2 dp, 7 steps, 5 dp either side | the same | the same |
| Pebble, Graphite | about 16 by 10 dp, 1.5 dp outline | the same | about 6 by 4 dp, 0.8 dp outline |
| Pebble's path, Graphite | 1.2 dp, dots every 5 dp | the same | 0.6 dp, dots every 2.5 dp |

"Wide by tall" is the largest of the 7 seeded outlines; [`stones.md`](stones.md) gives each
stone's shape.

## Drawing order

Back to front: the board disc, its edge and dotted guide, the hatching of a closed triangle,
pebble paths, fogged lines, the opponent's lines, the player's lines, danger lines, the scribble and
crack, the line being dragged, pebbles, then the stones (halo, fill, outline, rune).

Lines run from stone centre to stone centre. Each stone's halo covers their ends, so a line never
touches a stone.

## The pieces

- **A line** is spun like thread: a curve that sags 3.5% of its length below the straight line,
  in its owner's ink.
- **A danger line** shows on the player's turn, every one at once: each free line that would close
  one of the player's own triangles, dashed in Ember with flat ends. It sees only what the player
  sees, so a fogged line never makes one. Its three pulses are D-03's.
- **A fogged line** is a thin Graphite line drawn twice, like a pencil gone over. Graphite alone is
  too close to the inks to tell apart (see [Checks](#checks)), so its shape does it: two thin
  strokes against one thick thread.
- **A closed triangle** is hatched in its owner's pale ink, scribbled over in its owner's ink and
  cracked in the Board colour, like a crossed-out sum.
- **The line being dragged** is a thin straight Graphite line from the stone to the finger, with
  a soft Graphite disc, 28 dp across at 18% opacity, under the finger.
- **A pebble** sits in the middle of its path, the path dotted in Graphite
  ([`stones.md`](stones.md#the-pebble)).

## Picking a line

Drag from one stone to another, or tap two stones. A touch inside a stone's 72 dp touch circle
picks that stone. Material asks for 48 dp at least; the circles can be larger because the stones
stand far apart. On the smallest board, 7 points on a 320 dp phone, neighbouring circles still
stay 19 dp apart, so a touch never lands in two.

## Around the board

The opponent faces the player across the board, like a duel: its round picture above, the
player's row below.

| | 360 dp phone | 320 dp phone |
| --- | --- | --- |
| Top row | 48 dp: Pause (48 by 48), the level in Figtree 14/20 bold Graphite, a boss's rounds | the same, 8 dp from the top |
| Opponent's picture, round, Card colour, 1.5 dp Pencil edge | 104 dp | 64 dp |
| Opponent's name | Figtree 20/28 bold, Moss, centred under the picture | the same |
| Board's top below the name | 8 dp | 4 dp |
| Player's row below the board | 10 dp: spool and "You" in Figtree 20/28 bold Ember; free lines at the right, the number 20/28 extra bold with tnum | 4 dp, the same row |
| Note under the player's row | Figtree 16/24 Pencil, one line | none: no room |
| Turn mark | a 2.2 dp thread under the name of the side to move, in its ink | the same |
| Charm button | 72 by 56 dp, 16 dp corners, 2 dp Moss pale edge on Card; 40 dp above the bottom | the same, 24 dp above the bottom |
| Charm count | 22 dp Ember disc, Paper digits, Figtree 12 extra bold | the same |

A boss's rounds are three 10 dp rings in Ember at the right of the top row, filled for each round
won. Fraunces is used only for headings, never for numbers ([decision 0003](../decisions/0003-look-moss-and-ember.md)).

## The level card

The card shows the board as a 48 dp picture beside the opponent and the charm. Its stones are
smaller than D-05's card stones and **carry no rune**: at 48 dp the runes turn to specks, and
D-05's larger stones cover most of the lines. The card only has to show the board's shape, its
pebbles and any lines it starts with.

<img src="board/card.svg" alt="The level card's board at actual size and four times, light and dark: chosen, small stones without runes; not chosen, D-05's larger stones with runes" width="720">

## Colour roles

The board's colours are decision 0003's. For the app's Material theme, the roles map as follows,
in light and dark alike; roles not listed keep the core's defaults.

| Material role | Colour | Used for |
| --- | --- | --- |
| `primary` | Moss | Main buttons, such as Play |
| `onPrimary` | Paper | Text on main buttons |
| `secondary` | Ember | The player's marks: the charm count |
| `onSecondary` | Paper | Digits on the charm count |
| `background`, `surface` | Paper | The screen around the board |
| `surfaceContainer` | Card | Cards, sheets and dialogs, such as the level card |
| `onSurface`, `onBackground` | Pencil | Text and icons |
| `onSurfaceVariant` | Graphite | Secondary text |
| `outline` | Graphite | Edges that must be seen |
| `outlineVariant` | Moss pale | Quiet edges, such as a charm button's |

## Checks

Ratios use the WCAG 2 formula, cut (not rounded) to two decimals, as on [`looks.md`](looks.md).
These are the pairs this page adds; the board's other pairs are on [`looks.md`](looks.md#checks)
and [`stones.md`](stones.md#checks).

| What | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Fogged line | Graphite on board | 3 | 6.50 | 6.44 |
| Line being dragged | Graphite on board | 3 | 6.50 | 6.44 |
| Danger line | Ember on board | 3 | 5.32 | 10.62 |
| Turn mark, name | Ember on paper | 4.5 | 4.82 | 11.35 |
| Opponent's name | Moss on paper | 4.5 | 11.50 | 5.27 |
| Free lines, note | Pencil on paper | 4.5 | 11.56 | 14.11 |
| Level, "free lines" | Graphite on paper | 4.5 | 5.89 | 6.88 |
| Card text | Pencil on card | 4.5 | 13.90 | 12.43 |
| Card secondary text | Graphite on card | 4.5 | 7.07 | 6.06 |
| Play button | Paper on Moss | 4.5 | 11.50 | 5.27 |
| Charm count | Paper on Ember | 4.5 | 4.82 | 11.35 |
| Charm icon | Pencil on card | 3 | 13.90 | 12.43 |
| Charm button edge (quiet; the icon carries it) | Moss pale on card | – | 1.69 | 1.28 |

Every pair with a target meets it.

**A fogged line against the inks.** Lightness ratio and ΔE2000, as on
[`looks.md`](looks.md#keeping-the-sides-apart), between Graphite and each side's ink:

| View | Light: Ember | Light: Moss | Dark: Ember | Dark: Moss |
| --- | --- | --- | --- | --- |
| Seen | 1.22 / 22 | 1.95 / 22 | 1.64 / 20 | 1.30 / 23 |
| Greyscale | 1.22 / 5 | 1.94 / 14 | 1.63 / 12 | 1.31 / 7 |
| Protanopia | 1.02 / 16 | 1.88 / 15 | 1.54 / 18 | 1.23 / 16 |
| Deuteranopia | 1.34 / 19 | 1.99 / 15 | 1.71 / 20 | 1.35 / 14 |
| Tritanopia | 1.21 / 21 | 1.93 / 26 | 1.54 / 17 | 1.31 / 29 |

Graphite is close in lightness to Ember on light paper (1.22) and to Moss on dark (1.30), and in
greyscale it differs from Ember by only 5. Colour alone would not keep a fogged line apart, so it
is drawn as two thin strokes instead of one thick thread.

## Redrawing

[`board/draw.py`](board/draw.py) draws every image on this page, checks every position and prints
the tables. `--canvas <folder>` also writes the canvas's frames and its `canvas.json`, ready to
publish to the Sixth Stone canvas. Run from the repository root:

```sh
python3 docs/design/board/draw.py
python3 docs/design/board/draw.py --canvas /tmp/sixthstone-canvas
```

It needs only Python 3, and takes its colours, stones, runes and pebble from
[`looks/draw.py`](looks/draw.py) and [`stones/draw.py`](stones/draw.py).
