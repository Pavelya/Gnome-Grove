# The map

How Sixth Stone draws its map pages, in the Moss and Ember look
([decision 0003](../decisions/0003-look-moss-and-ember.md)) and its rune stones
([decision 0012](../decisions/0012-parts-drawn-as-rune-stones.md)). World 1, Mossy Meadow, is the
first page drawn; every world's page follows the same rules. The world's doodles are on
[`worlds.md`](worlds.md) and their prompts on [`illustrations.md`](illustrations.md).

The frames are on the canvas, **[Sixth Stone canvas](https://claude.ai/artifact/HbQgPG4MLBjmnZMeq9dx11)**,
in the rows below the board's: light first, dark below, the measurements on a tall sheet at the
right.

| Frame | What it shows |
| --- | --- |
| The whole page in progress | World 1's page from the start place at the foot to Thistle's lair at the top: levels 1 to 6 passed with 0 to 3 stars, 7 next, the rest locked, the mini-boss at 8, the chest after 10, the boss at 15 |
| As the map opens | The same page on a 360 by 800 dp phone, scrolled so level 7 sits near the thumb, with the header, Settings, Today's puzzle, the margin and 1 vs 1 over it |
| The level card over it | D-01's level card for level 7 over that screen, dimmed |
| Thistle beaten | The top of the page once the boss is beaten: the lair's pennant fallen, all 15 levels passed, the path walked on to World 2's start |
| Map measurements | The numbers below, the stand-ins and the script's checks |

Level 4 shows 0 stars: it is a 5-point level passed on a draw, which gives no star.

<img src="map/page.svg" alt="World 1's whole map page, light and dark: a path climbing from a start place at the foot through 15 level stones to a lair at the top, levels 1 to 6 passed with their stars, level 7 next in moss with an ember ring, the rest locked, doodles as dashed stand-ins on both sides" width="380">

## The layout is the core's

Where each part sits and how the map flows are the series' core, as on Pinfold's map:

- **One page per world, scrolling up.** The pages stack, so the path climbs out of World 1's lair
  into World 2's start place. A locked world's page is not shown.
- **What stays put** while the page scrolls under it: the header (the world, its name and its
  stars), Settings at the top right, Today's puzzle under it, the margin's Shop, Stats and Rules
  at the bottom left, and 1 vs 1 at the bottom right.
- **No Play button on the map.** A tap on a level stone opens its level card. The map opens with
  the next level near the thumb, 560 dp down the screen, above 1 vs 1 and clear of the margin.
- **A chest every 10 levels,** and the boss at the top of the page.

How each part is drawn is Sixth Stone's: kraft paper with no ruled lines, no tape and no sticky
notes. Level stones stand where Pinfold has circles, the path is a thread, stars are small stones,
and Today's puzzle and 1 vs 1 are slabs on a hatched foot, like every button.

The header leaves out the player's title for now: Sixth Stone has not named its titles. When it
does, the title goes before the stars, as on the core's map.

## The level stone

<img src="map/stones.svg" alt="A level stone in each state at actual size and twice, light above dark, each with its 64 dp touch circle dashed: locked, passed with 0, 2 and 3 stars, the mini-boss locked in a stone ring, the boss passed, and the next level in moss on a hatched foot with an ember ring and the word Next" width="720">

- **Passed:** a stone in the Board colour with a Pencil edge, its stars as three small standing
  stones under it, Ember when won.
- **Next:** the largest stone on the page, in Moss on a hatched foot like Play, ringed twice in
  Ember thread, with "Next" beside it.
- **Locked:** only an outline, in Graphite on the paper. It is shown, not tapped.
- **A boss:** the stone stands in a hand-drawn stone ring, like the opponent's picture on the
  board, with the boss's name under it: Thistle at 8 (the mini-boss) and at 15.

## The path

The path runs from stone centre to stone centre, and each stone's Paper halo covers its ends, so
it never touches a stone, as a line on the board never does. The way walked is Ember thread; the
way ahead is Graphite dots. Each piece bows a little to one side, the next to the other, so the
path winds.

The start place and the chest sit on the path, over its ends. Once the boss is beaten the path
bends round the lair and climbs on to the next world's start place, with that world's name
written at the foot of its page.

## Sizes

Everything in dp, on a 360 by 800 dp phone.

| | 360 dp phone |
| --- | --- |
| Level stone | a standing stone in a 44 dp box, at most 34 by 40 dp; the level in Figtree 16 extra bold with tnum |
| Passed | Board fill, 2 dp Pencil edge, Pencil number; its stars under it |
| Next | a 56 dp stone, at most 40 by 51 dp, in Moss with a 2 dp Pencil edge, on a 4 dp hatched foot; the number in Figtree 20 extra bold Paper; an Ember ring drawn twice, 68 dp across, 2 and 1.4 dp; "Next" in Figtree 14 extra bold Ember, 8 dp outside the ring |
| Locked | Paper fill, 1.5 dp Graphite edge, Graphite number; not tappable |
| Halo round a stone | 3 dp of Paper, so the path never touches a stone |
| Touch circle | 64 dp round every level stone (Material asks for 48 dp at least) |
| From one level to the next | 80 dp up the page; the chest takes one more step after level 10; levels stand 112 to 290 dp from the left |
| Stars | three standing stones in a 14 dp box, 2 dp apart, their top 26 dp under the stone's centre: won in Ember with a Pencil edge and a Paper star; not won in Board with a Graphite edge and star; each with a 1.5 dp Paper halo |
| A boss's stone | the level stone in a 2.5 dp Pencil ring, 58 dp across, drawn by hand (Graphite while locked); its name in Figtree 12/16 extra bold Moss under the stone, or under its stars |
| The way walked | 3 dp Ember, round ends, from stone to stone |
| The way ahead | Graphite dots, 2.4 dp, every 7 dp |
| A piece of path | a curve from centre to centre that bows 8% of its length to one side, the next to the other |
| World's name | at the foot of its page, 24 dp from the left: "World 1" in Figtree 14/20 bold Graphite, the name in Fraunces 24 with a 2.2 dp Moss thread |
| Stand-in | the picture's box in a 1.2 dp dashed Graphite outline, with its picture name in Figtree 12 bold Pencil and its prompt in 11 Graphite, inside or under the box |
| Page | 360 by 1760 dp; World 2's page stacks on top of it |
| Scrolling | one page scrolls 960 dp on an 800 dp screen; the map opens with the next level 560 dp down the screen, near the thumb |

What stays put while the page scrolls:

| | 360 dp phone |
| --- | --- |
| Header | on 124 dp of Paper, 24 dp from the left and top: "World 1" in Figtree 14/20 bold Graphite, the world's name in Fraunces 30/38 with a 2.2 dp Moss thread, then an 18 dp Ember star stone and "11 of 45" in Figtree 14/20 bold with tnum, "stars" in Graphite |
| Settings | a 40 dp stone with a cog carved in, in a 48 dp button, 12 dp from the right and 20 dp from the top |
| Today's puzzle | a 156 by 64 dp Card slab on its 5 dp foot, 12 dp from the right, 84 dp down: "Today's puzzle" in Figtree 15/20 extra bold, the streak in 12/16 Graphite |
| Margin | Shop, Stats and Rules: 40 dp stones with their mark carved in, the word in Figtree 12/16 bold under each, in 56 by 64 dp buttons, 4 dp from the left, 576 dp down and 4 dp apart |
| 1 vs 1 | a 172 by 80 dp Card slab on its 5 dp foot, 12 dp from the right and 24 dp from the bottom: "1 vs 1" in Figtree 22/28 extra bold, the first 1 Ember, the second Moss; two lines in 12/16 Graphite |
| Level card | D-01's card, over the map dimmed by 45% of a near-black (as on the canvas's LevelCard) |

Slabs and small stones are drawn as on [`board.md`](board.md#rune-stones).

## Stand-ins

Each doodle from the map sheets is drawn as a dashed box at the size and place it will have,
named by its picture and its prompt in [`illustrations.md`](illustrations.md). Places are in dp
from the page's top left. The pictures replace them after the design gate (D-04).

| Picture | Prompt | File | Box, dp | Top left, dp |
| --- | --- | --- | --- | --- |
| cloud | 7: map-world-1-nature | map_world_1_nature_cloud.png | 80 by 44 | 24, 120 |
| grass_small | 7: map-world-1-nature | map_world_1_nature_grass_small.png | 20 by 16 | 60, 480 |
| grass_short | 7: map-world-1-nature | map_world_1_nature_grass_short.png | 24 by 20 | 300, 552 |
| clover | 7: map-world-1-nature | map_world_1_nature_clover.png | 56 by 48 | 290, 692 |
| moss | 7: map-world-1-nature | map_world_1_nature_moss.png | 72 by 40 | 24, 786 |
| fern | 7: map-world-1-nature | map_world_1_nature_fern.png | 48 by 72 | 28, 900 |
| ladybird | 7: map-world-1-nature | map_world_1_nature_ladybird.png | 40 by 32 | 300, 1100 |
| snail | 7: map-world-1-nature | map_world_1_nature_snail.png | 56 by 40 | 286, 1216 |
| daisies | 7: map-world-1-nature | map_world_1_nature_daisies.png | 64 by 56 | 20, 1262 |
| hedge | 7: map-world-1-nature | map_world_1_nature_hedge.png | 96 by 44 | 24, 1400 |
| hill | 7: map-world-1-nature | map_world_1_nature_hill.png | 100 by 52 | 252, 1556 |
| grass_tall | 7: map-world-1-nature | map_world_1_nature_grass_tall.png | 28 by 28 | 52, 1604 |
| lair | 8: map-world-1-places | map_world_1_places_lair.png | 136 by 104 | 132, 184 |
| lair_beaten | 8: map-world-1-places | map_world_1_places_lair_beaten.png | 136 by 104 | the lair's place, once the boss is beaten |
| start | 8: map-world-1-places | map_world_1_places_start.png | 128 by 64 | 116, 1600 |
| closed | 4: chest | chest_closed.png | 64 by 48 | 144, 712 |

The chest is Sixth Stone's own, from Prompt 4: the core has no chest picture. The Thistle-beaten
frame also shows World 2's start place, `start` of Prompt 11 (`map-world-2-places`).

## Checks

The script that draws the page checks it, and fails if any check does:

- every level stone's touch target is at least 48 dp (it is 64 dp), each stone fits inside it,
  no two overlap, and all are inside the screen's width;
- no stand-in covers another, a level stone's touch circle, the stars, a name or the path;
- as the map opens, the next level and "Next" are clear of everything that stays put, and with the
  boss beaten its stone and name are too;
- the stars add up to the header's count, and every stand-in names a picture of Prompts 7 and 8.

Ratios use the WCAG 2 formula, cut (not rounded) to two decimals, as on [`looks.md`](looks.md).
These are the pairs the map adds.

| What | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Number on a passed level | Pencil on board | 4.5 | 12.77 | 13.20 |
| Number on the next level | Paper on Moss | 4.5 | 11.50 | 5.27 |
| Number on a locked level | Graphite on paper | 4.5 | 5.89 | 6.88 |
| A locked stone's outline | Graphite on paper | 3 | 5.89 | 6.88 |
| The way walked | Ember on paper | 3 | 4.82 | 11.35 |
| The way ahead, dotted | Graphite on paper | 3 | 5.89 | 6.88 |
| "Next" and its ring | Ember on paper | 4.5 | 4.82 | 11.35 |
| A boss's name under its stone | Moss on paper | 4.5 | 11.50 | 5.27 |
| World's name, stars, margin words | Pencil on paper | 4.5 | 11.56 | 14.11 |
| "World 1", "stars", stand-in prompt | Graphite on paper | 4.5 | 5.89 | 6.88 |
| Today's puzzle, "vs" | Pencil on card | 4.5 | 13.90 | 12.43 |
| Streak, 1 vs 1's lines | Graphite on card | 4.5 | 7.07 | 6.06 |
| The player's 1 | Ember on card | 4.5 | 5.79 | 9.99 |
| The computer's 1 | Moss on card | 4.5 | 13.82 | 4.64 |
| A won star on the map | Ember on paper | 3 | 4.82 | 11.35 |

Every pair with a target meets it.

## Redrawing

[`map/draw.py`](map/draw.py) draws the images on this page, runs the checks and prints the
tables. The canvas's frames come from [`board/draw.py`](board/draw.py) `--canvas`, which writes
the map's frames with the board's. Run from the repository root:

```sh
python3 docs/design/map/draw.py
python3 docs/design/board/draw.py --canvas /tmp/sixthstone-canvas
```

It needs only Python 3, and takes its colours, stones, slabs and the level card from
[`board/draw.py`](board/draw.py).
