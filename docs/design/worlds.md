# Worlds: investigation and shopping list

Sixth Stone has 8 worlds: 4 at launch and 4 after it. Each world brings three picture sheets (its
boss, and two sheets of doodles for its map page), one music track, four small doodles drawn in
code, and its levels. Everything else comes from shared items made once for the whole game, or
from the series' shared core. This page defines each world and lists everything to make. The prompts
come later, once the owner approves this list.

**Launch shopping list, in short:** 15 picture sheets from ChatGPT, 6 music tracks from Suno,
4 source sounds from Suno Sounds or a phone, and the rest made in code. Details are in
[The shopping list](#the-shopping-list).

## Two words: world and theme

These words mean what they mean in Pinfold (its decision 0028), and this repository keeps that.

- **A world is a chapter of the campaign:** its levels, its new idea, its boss, its map page and
  its music. Every map page is drawn as ink doodles on the game's kraft paper, whatever theme the
  player picked. A world may add small doodles beside the opponent's picture. It never changes the
  board, the lines or the board sounds.
- **A theme is what the player picks for the board:** how the paper, points, lines and closed
  triangles look, and the sounds made on the board. It is the same in every world. At launch
  there is one: Sixth Stone's own look (decision X-06 in [`start-here.md`](../start-here.md)). More
  themes can come later as cosmetics in the Shop.

So a world never needs board art, and a theme never needs a map page.

## Decisions to approve

The design doc ([Design Solution](https://claude.ai/artifact/2m1AmehcNFonHGjaAQAoQY))
assumed painted art. On the core's ink look, some of it changes. Each choice below has a default;
the shopping list counts the default.

| # | Question | Default | Why |
| --- | --- | --- | --- |
| 1 | Who is the opponent in ordinary levels? | **A gnome**: one small gnome in a moss hat, with the core's moods and strength looks | The repository is Gnome Grove, and gnomes are the forest's tricksters. Pinfold's ink blot belongs to Pinfold |
| 2 | Does the mini-boss (level 8) need its own character? | **No.** Level 8 is a first meeting with the world's boss, its trick at its weakest | Saves 4 picture sheets. The design doc's sidekicks can come after launch |
| 3 | Does Lumi, the moon-moth guide, stay? | **No.** The tutorial uses the core's notes and pointing hand, as Pinfold does | One character fewer, and the core's tutorial already works |
| 4 | Are the points' rune marks pictures? | **No.** They're 7 short pen paths drawn in code | They stay crisp at any size and follow every theme |
| 5 | Is the chest the same in every world? | **Yes**, taken from the core if it ships one | It's already drawn in the same ink style |
| 6 | Which board themes at launch? | **One: Sixth Stone's own look (X-06).** Shop themes come after launch, from Sixth Stone's own ideas | So Sixth Stone doesn't look like Pinfold. Which Shop themes come later is decided then. None is reused from another game of the series (Pinfold's [decision 0053](https://github.com/Pavelya/dots/blob/main/docs/decisions/0053-series-cosmetics-per-game.md)) |
| 7 | Do the four after-launch worlds keep the design doc's names and bosses? | **Yes**, as listed below | They're already designed and measured |

## What every world brings

| Item | What it is | Made with |
| --- | --- | --- |
| Boss sheet | The boss drawn three times: smug, doing its trick, beaten | ChatGPT, one sheet |
| Map: nature sheet | 8 to 10 separate doodles of the world's landscape, placed beside the path | ChatGPT, one sheet |
| Map: places sheet | The boss's lair (unbeaten, and beaten with its flag fallen), and the place at the foot of the path | ChatGPT, one sheet |
| Board touches | 4 small line doodles beside the opponent's picture in this world's levels | Code, from paths on the canvas |
| Music | One looping track for the world's boards | Suno |
| Charm | The charm the boss gives: its picture is on the shared charm sheet; its sound in [Sounds](#sounds-shared-by-every-world) | Shared |
| Level files and map layout | 15 levels; where each doodle sits beside the path | Engine data and app data |

Every boss is drawn the core's way: one creature in moss ink with white eyes and thick angry
eyebrows, wearing something ember-orange on its head like a crown that slips off when it's beaten.
It's about as wide as it is tall, to fill the square picture above the board.

## The map

The map's layout and flow are the core's: one page per world, scrolling up. How it is drawn is
Sixth Stone's, in the same rune stones as every other screen
([decision 0012](../decisions/0012-parts-drawn-as-rune-stones.md)): kraft paper with no ruled
lines, tape or sticky notes. The game draws the path, the level stones, the stars and the world's
name; the pictures are doodles placed beside the path. Sizes and World 1's page are on
[`map.md`](map.md).

```
   [boss lair]          level 15: the boss; its lair from the places sheet
      |                 (beaten once passed)
   14 ... 11
      |
   [chest]              after level 10, shared
   9 ... 8 (mini-boss)  level 8: the boss's first meeting
      |
   7 ... 1
      |
   [start place]        foot of the path, from the places sheet
  doodles from the nature sheet sit on both sides of the path, all the way up
```

When a world is beaten, the page turns to the next world. A locked world's page is not shown;
the core's "More worlds are coming" note sits at the top of the last page.

## The eight worlds

The game takes place in the Grove, an old forest where six rune stones hold its magic. Each
world is a part of the forest, and each boss is a forest trickster.

### World 1: Mossy Meadow (launch)

- **New idea:** the rule itself, from 4 points to 6, with the danger warning on.
- **Mood:** a bright open meadow at the edge of the forest. Calm, welcoming.
- **Boss: Thistle, a hedgehog.** Trick: erases one of its own lines each round; the player gets a
  Snip for each round of the fight and at the mini-boss (decision 0008). Crown: a small ember-orange
  apple stuck on its spines. Doing its trick: leaning forward, two cut line ends flying. Beaten:
  curled half into a ball, the apple rolling off. Gives **Snip**.
- **Map, nature:** clover, a mound of moss, daisies, a fern, a ladybird, a snail, a low hedge, a
  rolling hill, a small cloud, grass tufts.
- **Map, places:** lair: a hollow log under a hedge with an ember-orange pennant; beaten: the
  pennant fallen. Start: a ring of six small standing stones.
- **Board touches:** a clover leaf, a daisy, a snail shell spiral, a grass tuft.
- **Music:** calm, sunny, welcoming; light flute and harp.

### World 2: Foggy Fen (launch)

- **New idea:** hidden lines. Fog hides some of the opponent's lines.
- **Mood:** a misty marsh at dusk. Quiet, a little mysterious, never scary.
- **Boss: Bog Wisp, a will-o'-the-wisp.** Trick: hides 3 lines in fog, one more each round. A
  floating teardrop flame with a face. Crown: a tiny ember-orange lantern hanging from its curled
  tip. Doing its trick: puffing out two fog clouds. Beaten: shrunk and flickering, the lantern
  dropping. Gives **Firefly**.
- **Map, nature:** reeds and cattails, lily pads with a frog, a heron, a dead tree, fog swirls, a
  dragonfly, marsh grass, a small rowing boat in the reeds.
- **Map, places:** lair: a crooked hut on stilts with an ember-orange pennant; beaten: the pennant
  fallen, the fog swirls gone. Start: a short wooden boardwalk.
- **Board touches:** a reed, a ripple, a dragonfly, a fog swirl.
- **Music:** misty flutes over a low drone; slower and more spacious than World 1.

### World 3: Mushroom Hollow (launch)

- **New idea:** lines that move.
- **Mood:** a mossy hollow full of mushrooms. Playful, a little mischievous.
- **Boss: the Gnome Gang**, three gnomes on one picture: the ordinary gnome's big brothers. Trick:
  moves one of your lines every 4th turn, every 3rd in round 3. Crown: their three ember-orange
  pointed hats. Doing its trick: two of them carrying a line between them like a rope. Beaten:
  tumbled in a heap, the hats slipping off. Gives **Gnome**.
- **Map, nature:** toadstools of different sizes, puffballs, a tree stump, acorns, a beetle, a
  lantern on a stick, fallen leaves, one tiny toadstool.
- **Map, places:** lair: a big toadstool house with a round door and an ember-orange pennant;
  beaten: the door open, the pennant fallen. Start: a fairy ring of tiny mushrooms.
- **Board touches:** a mushroom, an acorn, a spore puff, a small spiral.
- **Music:** bouncy bassoon and pizzicato; cheeky.

### World 4: Windy Willows (launch)

- **New idea:** lines that change owner.
- **Mood:** a riverbank of willows on a windy day. Lively, airy.
- **Boss: Magpie**, a vain collector of shiny things. Trick: hands you one of its own lines per
  round; in round 3 two, the first on its 4th turn at the earliest and the second at least 4 turns
  later (decision 0010). Crown: an ember-orange bottle cap worn like a crown. Doing its trick: wings
  spread, a moss thread dangling from its beak and another from one foot: its own lines, which it
  hands over. Beaten: feathers ruffled, the cap slipping off. Gives **Magpie**.
- **Map, nature:** weeping willows, a kite, blowing leaves, wind swirls, a weathervane, a
  dandelion clock with seeds flying, a river bend, a feather.
- **Map, places:** lair: a big messy nest high in a willow, a few shiny trinkets in it, an
  ember-orange pennant; beaten: the pennant fallen, the trinkets scattered. Start: a small wooden
  footbridge.
- **Board touches:** a leaf, a wind swirl, a feather, a dandelion seed.
- **Music:** airy strings and chimes; light, a little restless.

### World 5: Stony Brook (after launch)

- **New idea:** blocked paths (pebbles), and boards that start half drawn.
- **Boss: Mossback, a slow mossy troll.** Trick: drops pebbles. Crown: an ember-orange flower
  growing in the moss on its head. Gives **Pebble**.
- **Map:** river stones, a stream, a fish, a water wheel, a cairn, an otter, a mossy rock, a small
  waterfall. Lair: a stone bridge with the troll's cave under it. Start: stepping stones.
- **Music:** marimba and water textures.

### World 6: Moonlit Glade (after launch)

- **New idea:** the 7-point board; the player starts more often.
- **Boss: Sleepy Owl.** Trick: skips its turn at the worst moment for you. Crown: an ember-orange
  nightcap. Gives **Snooze**.
- **Map:** a crescent moon and stars as doodles (never a dark sky, as on Pinfold's Night sky page),
  a moth, a sleeping fox, bell flowers, a tall pine, an owl feather. Lair: a hollow oak with an owl hole. Start: a
  clearing with a lantern.
- **Music:** celesta and a soft pad; dreamy.

### World 7: Twin Oaks (after launch)

- **New idea:** double turns.
- **Boss: the Twin Squirrels**, two on one picture. Trick: make you draw two lines. Crown: two
  ember-orange acorn caps. Gives **Twin Spin**.
- **Map:** an oak, oak leaves, a rope swing, a ladder, a pile of nuts, a pine cone, a bucket on a
  rope. Lair: two oaks joined by a
  rope bridge. Start: a tree with a knot-hole door.
- **Music:** a lively fiddle.

### World 8: The Heartwood (after launch)

- **New idea:** everything, with the danger warning off, on all three board sizes.
- **Boss: the Sixth Stone**, an ancient rune stone with a face. It plays perfectly. Crown: a ring
  of small ember-orange flowers. Its reward is Endless mode.
- **Map:** giant roots, ancient trees, standing stones, glowing mushrooms drawn as plain doodles.
  Lair: a stone circle inside a giant hollow tree. Start: a root archway.
- **Music:** the main melody, full and solemn.

## Items shared by every world

| Item | What it is | Made with |
| --- | --- | --- |
| The gnome: moods | The ordinary opponent drawn six times: happy, smug, worried, upset, surprised, sulky | ChatGPT, one sheet |
| The gnome: strengths | Three times: sleepy (beginner, easy), calm (steady, normal), sharp (hard, expert) | ChatGPT, one sheet |
| Charms | The 7 charms as small doodles: scissors, a firefly jar, a gnome, a magpie, a pebble, a sleeping owl, two squirrels | ChatGPT, one sheet |
| Chest | Closed and open | The core's, or one sheet |
| Charm buttons | Small icons in the booster bar | Material Symbols where one fits (scissors), otherwise code |
| Rune marks | 7 marks for the points | Code |
| App icon and feature graphic | A gnome hat over a triangle of three points | Drawn from the app's own pictures, as Pinfold's store images are |

The moods follow the core's moments, mapped to Sim on [`motion.md`](motion.md#faces) (for example, smug when the player
has 2 safe lines or fewer, worried when the gnome does).

## Board themes

A board theme sets how Sim's board pieces look and sound. Sim adds the same list of values to
every theme. The launch look's values, with their sizes, are on [`board.md`](board.md); its
colours and paper are decision 0003's.

| Board element | Sixth Stone's own look (launch) |
| --- | --- |
| Point | A small standing stone with its rune mark carved in |
| Line | Spun out like thread from point to point, with a slight sag that settles |
| Line being dragged | A light pencil line following the finger |
| Danger line | Dashed in the player's ink, pulsing three beats |
| Closed triangle | Cracks, then is scribbled over in its owner's ink, its area hatched in its owner's pale ink |
| Fogged line | A thin grey pencil line, drawn twice |
| Pebble (after launch) | A small, flat, hatched pebble with a tuft of moss, on a dotted path |

Every value is drawn in code, so a theme needs no ChatGPT art, and its board sounds are made in
code too. That makes later Shop themes cheap: each is a list of colours, shapes and sound recipes.

Every Shop cosmetic is Sixth Stone's own: its themes, piece styles and line effects, with their
ideas, names, colours, shapes and board sounds (Pinfold's
[decision 0053](https://github.com/Pavelya/dots/blob/main/docs/decisions/0053-series-cosmetics-per-game.md)).
No cosmetic of another game of the series comes here, under its own name or a new one. So Star
chart and Neon arcade stay Pinfold's. A painted "Gnome Grove" theme fits the rule.

## Sounds shared by every world

Board sounds belong to the theme. The list below is the launch look's. Sounds the core already has are
reused; only the ones marked **new** are made for Sim.

| Sound | When | Source |
| --- | --- | --- |
| `sfx_line_1`, `_2`, `_3` **new** | A line is drawn. The computer's plays at 85% speed | `fx_pen_line`: a short straight ballpoint stroke |
| `sfx_scribble` **new** | A triangle is closed and scribbled over | `fx_pen_scribble`: a quick pen scribble |
| `sfx_danger` | A danger line shows | Core (the threat knock), in code |
| `sfx_safe_low` | The player's safe lines drop to 2. Once a game | Core (the low tick), in code |
| `sfx_boss_turn` | A boss announces its trick | Core, in code |
| `sfx_snip` **new** | Snip used | `fx_scissors_snip`: one snip of small scissors |
| `sfx_fog` **new** | Bog Wisp hides lines in fog | Code: a soft low pluck with a slow wobble |
| `sfx_firefly` **new** | Firefly used | Code: a soft rising chime |
| `sfx_gnome` **new** | Gnome used, and the Gnome Gang's trick | Code: two bouncy notes, a hop |
| `sfx_magpie` **new** | Magpie used, and the Magpie's trick | `fx_wing_flap`: a quick flap, like a page flicked |
| `sfx_wake` **new** | The sixth stone wakes (tutorial lesson 4, World 8's boss) | Code: a soft knock, then a two-note chime |
| `sfx_pebble` **new** (after launch) | Pebble used | `fx_pebble_drop`: a small stone set down on wood |
| `sfx_snooze` **new** (after launch) | Snooze used | Code: three falling notes |
| `sfx_twin` **new** (after launch) | Twin Spin used | `sfx_line` twice, fast |
| `sfx_win`, `sfx_lose`, `sfx_draw`, `sfx_star`, `sfx_world_open`, `sfx_reward` | Results and the map | Core, in code |

New source sounds come from Suno Sounds (One Shot) first, and a phone recording if Suno's version
isn't clean after three tries. Pinfold's sound doc has the recording steps.

## The shopping list

### Pictures (ChatGPT)

| Sheet | Contents | For |
| --- | --- | --- |
| `opponent-moods` | The gnome, 6 moods | Launch |
| `opponent-strengths` | The gnome, 3 strengths | Launch |
| `charms` | 7 charm doodles | Launch (all 7 drawn at once, so they match) |
| `boss-world-1` | Thistle: smug, trick, beaten | Launch |
| `map-world-1-nature` | Meadow doodles | Launch |
| `map-world-1-places` | Hollow log (unbeaten, beaten), standing stones | Launch |
| `boss-world-2` | Bog Wisp | Launch |
| `map-world-2-nature` | Fen doodles | Launch |
| `map-world-2-places` | Stilt hut (unbeaten, beaten), boardwalk | Launch |
| `boss-world-3` | The Gnome Gang | Launch |
| `map-world-3-nature` | Hollow doodles | Launch |
| `map-world-3-places` | Toadstool house (unbeaten, beaten), fairy ring | Launch |
| `boss-world-4` | Magpie | Launch |
| `map-world-4-nature` | Willow doodles | Launch |
| `map-world-4-places` | Nest (unbeaten, beaten), footbridge | Launch |
| `boss-world-5` to `-8`, `map-world-5-…` to `map-world-8-…` | 3 sheets per world | After launch, 12 sheets |
| `chest` | Closed and open | Only if the core has none |

**Launch: 15 sheets.** Each is one ChatGPT generation in the core's four-ink style, with up to
two retries. The core's picture script cuts them, sets the inks and makes the dark and theme
versions.

### Music (Suno)

| File | Plays on | Mood | For |
| --- | --- | --- | --- |
| `music_map` | The map and everything over it | Warm, inviting; the main melody | Launch |
| `music_meadow` | World 1 boards, the tutorial, two-player games | Calm, sunny | Launch |
| `music_fen` | World 2 boards | Misty, spacious | Launch |
| `music_hollow` | World 3 boards | Bouncy, cheeky | Launch |
| `music_willows` | World 4 boards | Airy, a little restless | Launch |
| `music_boss` | Boss levels in any world | Mischievous tension, never scary | Launch |
| `music_boss_tense` | The boss level when the player has 2 safe lines or fewer | The same track, tighter | Optional |
| `music_brook`, `music_glade`, `music_oaks`, `music_heartwood` | Worlds 5 to 8 | As in each world above | After launch |

### Source sounds (Suno Sounds, or a phone)

| File | For |
| --- | --- |
| `fx_pen_line` (three versions) | Launch |
| `fx_pen_scribble` | Launch |
| `fx_scissors_snip` | Launch |
| `fx_wing_flap` | Launch |
| `fx_pebble_drop` | After launch |

### Made in code (no shopping)

Rune marks, board touches (4 per world), every board element of every theme, the theme sounds,
the danger knock, the low tick, the boss-turn sound, the firefly, gnome, waking and snooze sounds, and
every result and map sound from the core.

### Budget check

- **ChatGPT:** covered by the owner's Pro plan.
- **Suno:** one month of Pro, as in Pinfold. Launch needs about 12 downloads (6 or 7 tracks, plus
  6 source sounds counting three pen-line versions), within the 20 downloads a month Pro allows.
  If Pinfold's Suno month and this one overlap, they share the same 20. Save Suno's terms as PDF on
  the day, as Pinfold does.
- **Phone recordings:** free, for any sound Suno can't make cleanly.

## Next

Once this page is approved:

1. **Picture prompts** are in [`illustrations.md`](illustrations.md), one prompt per sheet, with
   the name of every file each sheet becomes.
2. **Music and sound prompts** are in [`sound.md`](sound.md), with each track's key and speed,
   the Suno settings and the name of every file.
3. **Board touches and the map layout** are drawn on the canvas, per world.
