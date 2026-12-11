# The board

How Sixth Stone draws its board, its pieces and the frame around them, in the Moss and Ember look
([decision 0003](../decisions/0003-look-moss-and-ember.md)) with the standing stones of
[`stones.md`](stones.md). This page is the launch look's board theme: the sizes, the drawing rules
and the colour roles that the board view (A-01) is built from. The parts around the board are
drawn as rune stones ([decision 0012](../decisions/0012-parts-drawn-as-rune-stones.md)).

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
| Not chosen: B. Thread and tags | The level card and a game in play in the direction not chosen, below the frames |

The gnome and Bog Wisp on the frames are stand-ins drawn in code. The real pictures come from the
picture sheets ([`illustrations.md`](illustrations.md)) after the design gate (D-04). Where each
part around the board sits (top row, the opponent's place, the player's row, the charm bar, the
level card) is the series' core board view and screens; how each part is drawn is Sixth Stone's.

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
  sees, so a fogged line never makes one. How it draws in and pulses three beats is on
  [`motion.md`](motion.md#danger-lines).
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
| Top row | 48 dp: Pause, the level in Figtree 14/20 bold Graphite, a boss's rounds | the same, 8 dp from the top |
| Pause | a 40 dp stone, two 2.6 dp Pencil bars carved in, in a 48 dp button 8 dp from the left | the same |
| A boss's rounds | three 18 dp standing stones: won in Ember with a Pencil edge, to come in Board with an Ember edge | the same |
| Opponent's picture, round, Card colour, 1.5 dp Pencil edge | 104 dp | 64 dp |
| Its stone ring | 2.5 dp Pencil, drawn by hand, 8 dp outside the picture | the same, 6 dp outside |
| Opponent's name | Figtree 20/28 bold, Moss, 2 dp under the ring | the same |
| Board's top below the name | 8 dp | 2 dp |
| Player's row below the board | 10 dp: spool and "You" in Figtree 20/28 bold Ember; free lines at the right, the number 20/28 extra bold with tnum | 2 dp, the same row |
| Note under the player's row | Figtree 16/24 Pencil, one line | none: no room |
| Turn mark | a 2.2 dp thread under the name of the side to move, in its ink | the same |
| Charm button | a 76 by 64 dp slab: 59 dp of Card with 14 dp corners and a 2 dp Pencil edge, on a 5 dp hatched foot; 40 dp above the bottom | the same, 24 dp above the bottom |
| Charm count | a 24 by 22 dp Ember pebble, 1.5 dp Pencil edge, Paper digits in Figtree 12 extra bold | the same |

Fraunces is used only for headings, never for numbers ([decision 0003](../decisions/0003-look-moss-and-ember.md)).

## Rune stones

Every part around the board is drawn in ink as a stone
([decision 0012](../decisions/0012-parts-drawn-as-rune-stones.md)), so each screen belongs to the
game and none looks like a stock app or like Pinfold's notebook.

- **A slab** is a button or a card: a rounded rectangle in its fill colour with a 2 dp Pencil edge,
  standing on a foot of the same shape 5 dp lower, filled with the Board colour and hatched in
  Graphite. When pressed, the slab sinks 5 dp onto its foot and the foot is hidden; it rises when
  let go: down in 50 ms, up in 120 ms ([`motion.md`](motion.md#small-moves)).
- **A small stone** is Pause, Close, a goal or a strength mark: a standing stone
  ([`stones.md`](stones.md#how-an-outline-is-made)) with its mark carved in.
- **Drawn by hand, the same every time.** A slab's outline is a rounded rectangle traced through
  points: 3 round each corner (at 0°, 45° and 90° of the corner) and one every 48 dp along each
  side. Each point is nudged up to 1.2 dp in x and y (the tiles 1.4 dp, the ring 1.6 dp, the card 2.2 dp), by the generator in
  [`stones.md`](stones.md#how-an-outline-is-made) from the part's seed, then joined by a closed
  Catmull-Rom curve. Seeds: the card 41, Play 77, the charm button 13, the three tiles 60 to 62,
  the opponent's ring 91; standing stones: Pause 11, Close 5, the goals 8 to 10, the strength marks
  3 to 5, a boss's rounds 21 to 23.

## The level card

The card is a stone slab over the dimmed map ([`map.md`](map.md)). Under the world's name, three tiles show who you
play, the board and your charm; then the stars as three standing stones; then Play, the largest
thing on the card. Close is always in its top right corner.

| | 360 dp phone |
| --- | --- |
| The card | a stone slab over the dimmed map, 340 dp wide, 268 dp from the top of the screen: Card colour, 30 dp corners, 2 dp Pencil edge; a dotted Graphite guide 8 dp inside, as on the board |
| Close | a 40 dp stone with a 2.4 dp cross, in a 48 dp button, 12 dp from the card's top and 22 dp from the right |
| Heading | the world and level in Figtree 14/20 bold Graphite; the world's name in Fraunces 30/38, with a 2.2 dp Moss thread under it |
| Tiles | who you play, the board, your charm: three 96 by 124 dp slabs, 12 dp apart, Board colour, 16 dp corners, 1.5 dp Pencil edge; a 48 dp picture, the name in Figtree 14/18 extra bold, a line in 12/16 Graphite |
| Computer's strength | three small standing stones after its word, filled in Moss up to its strength |
| Stars | "Stars" in Figtree 14/20 bold Graphite, then three standing stones in a 44 dp box: won in Ember with a Pencil edge and a Paper star carved in; to win in Board with Graphite edge and star. Each has its words under it in Figtree 13/18 |
| Play | a 248 by 68 dp slab, 36 dp above the bottom: 63 dp of Moss with 16 dp corners and a 2 dp Pencil edge, on a 5 dp foot hatched in Graphite (0.9 dp lines every 3.2 dp); "Play" in Figtree 22 extra bold Paper |
| Pressed | a slab sinks 5 dp onto its foot, so the foot is hidden; it rises when let go |
| Drawn by hand | each outline is a rounded rectangle whose points are nudged up to 1.2 dp (tiles 1.4, the card 2.2) from a seed, so it looks drawn and stays the same on every phone |

The board is a 48 dp picture on its tile. Its stones are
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
| `secondary` | Ember | The player's marks: the charm count, won stars |
| `onSecondary` | Paper | Digits on the charm count |
| `background`, `surface` | Paper | The screen around the board |
| `surfaceContainer` | Card | Cards, sheets and dialogs, such as the level card |
| `onSurface`, `onBackground` | Pencil | Text and icons |
| `onSurfaceVariant` | Graphite | Secondary text |
| `outline` | Graphite | Edges that must be seen |
| `outlineVariant` | Moss pale | Quiet edges |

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
| Slab edge, stone outlines | Pencil on paper | 3 | 11.56 | 14.11 |
| Star carved in a won goal | Paper on Ember | 3 | 4.82 | 11.35 |
| Goal still to win, its star | Graphite on board | 3 | 6.50 | 6.44 |
| Button's hatched foot | Graphite on board | 3 | 6.50 | 6.44 |
| Computer's strength | Moss on board | 3 | 12.70 | 4.93 |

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
