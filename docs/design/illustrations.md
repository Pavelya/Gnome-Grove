# Illustrations

Every picture in Sixth Stone, with the exact ChatGPT prompt that makes it and the name of every
file it becomes. There are 29 sheets: 17 for launch (16 shipped and 1 reference for the icon) and
12 for the worlds after launch. Which pictures each world needs, and
why, is on [`worlds.md`](worlds.md).

Characters live around the board, never on it: the opponent's face above the board, the boss
faces, the charm pictures and the doodles on the map pages. The board itself is drawn in code.

## The look of every picture

- **Ballpoint ink on paper.** Clean pen lines of even weight with round ends, and shading by
  straight parallel hatching, as a person draws in a school notebook margin.
- **Four inks only:** dark moss-green ink `#182C13`, ember-orange ink `#9E470A`, pale moss-green
  `#B9C49F` and pale ember-orange `#E3B693`, plus white for the whites of eyes and teeth and for
  the gnomes' faces and hands. No other
  colours, no gradients, no glow. These are the light inks of Sixth Stone's look, Moss and Ember
  ([decision 0003](../decisions/0003-look-moss-and-ember.md)); the core's picture script makes the
  dark versions. If the look changes, change the hex values in every prompt before generating.
- **Transparent background, no paper.** The game draws the paper.
- **No letters, numbers, runes, signatures or logos** anywhere in a picture.
- **The opponent is moss.** The computer, the gnome and every boss play moss lines, so they are
  drawn in moss ink. Ember is the player's ink, used in pictures for accents: a boss's crown, a
  flag, a toadstool cap.
- **Every boss wears something ember-orange on its head like a crown,** which slips off when it's
  beaten.
  Each is about as wide as it is tall, so it fills the square picture above the board.

## Naming and storing

Every file has one name, set by its sheet. Never rename a file by hand.

| Stage | Where | Name | Example |
| --- | --- | --- | --- |
| 1. The sheet you keep | The private sources repository (CLAUDE.md, "Source files"): `~/school25-sources/sixthstone/art/sheets/` | `<sheet>.png`, the sheet name of its prompt | `boss-world-1.png` |
| 2. The log | `~/school25-sources/sixthstone/art/art_log.txt` | One line per kept sheet: date, sheet, ChatGPT plan, which try was kept | `2026-12-03 boss-world-1 ChatGPT Pro try 2, left image` |
| 3. Pictures in the app | The core's picture folder (Pinfold's: `app/src/main/res/drawable-nodpi/`) | `<sheet>_<picture>.png`, the sheet name with `_` for `-` | `boss_world_1_smug.png` |
| 4. Dark versions | Same folder | `<sheet>_<picture>_dark.png` | `boss_world_1_smug_dark.png` |
| 5. Theme versions (sheets marked **themed**) | Same folder | `<sheet>_<picture>_<theme>.png` and `..._<theme>_dark.png` | `boss_world_1_smug_<theme>.png` |
| 6. The register | `docs/assets.md` | One row per sheet, written by the core's script | — |

Stages 3 to 6 are done by the core's picture script (Pinfold's `make_pictures.py`), not by hand.
Each prompt below lists its picture names in the order the drawings appear on the sheet, row by
row from the top. Claude matches the script's numbered preview to those names.

Sheets marked **themed** are shown on the game screen, so each board theme gets its own
recoloured version. The others are shown only on the map, the level card or result notes, which
keep the kraft paper of Sixth Stone's look in every theme.

Boss pictures use the core's three names: `smug`, `attacking` (the boss doing its trick) and
`beaten`. The core's boss code looks for those names. Map lairs are always `lair` and
`lair_beaten`, and the foot of each path is `start`.

## Making the pictures

1. Make the sheets in the order below. **Prompt 1 comes first:** it fixes how the gnome looks.
2. Start a new ChatGPT chat for each prompt and paste the prompt exactly as written.
3. Three prompts (2, 3 and 12) start with an **Attach** box. It names one file: the sheet you
   kept from Prompt 1, `~/school25-sources/sixthstone/art/sheets/opponent-moods.png`. In the new
   chat, add that file with the + (or paperclip) button, paste the prompt, and send both in one
   message. The prompt's words "the attached sheet" mean that file. Every other prompt is sent
   with no file.
   Never attach anything we didn't make (the core's prompt rules).
4. Reject any picture with letters, numbers, a logo, a signature, a watermark, a character someone
   would recognise, or colours outside the four inks, and ask again, up to two more tries. If a
   prompt keeps failing, say so: the prompt changes on this page, not the rules.
5. Check the drawings stand apart, with clear empty space between them. The script cuts a sheet
   cleanly only then. It joins drawings whose outline boxes overlap, even when the ink doesn't
   touch (a long tail reaching under the next drawing). Claude then moves the drawings apart on
   the kept sheet, moving pixels and redrawing nothing, and the log line says so.
6. Check that the faces read at 48 dp: hold the phone at arm's length with the sheet zoomed to
   about a thumbnail. If the eyes and mouth don't read, ask again.
7. Save the kept sheet as `<sheet>.png` in `~/school25-sources/sixthstone/art/sheets/` and add its
   line to `art_log.txt`. Commit and push both in the sources repository in the same sitting, so
   the copy on GitHub is the backup.
8. Give Claude the folder. Claude cuts the sheets, makes the dark and theme versions, puts them on
   the canvas, fills the register and opens the pull request.

## How the kept sheets cut

The script's `preview` numbers the drawings on each kept sheet. Every launch sheet cuts into one
drawing per picture, in the order listed under its prompt, except these:

| Sheet | Drawings | Pictures |
| --- | --- | --- |
| `boss-world-2` | 4 | `smug` is drawings 1 and 4 (its shadow floats apart); `attacking` 2, `beaten` 3 |
| `map-world-1-nature` | 12 | The grass tufts come smallest first: `grass_small` 10, `grass_short` 11, `grass_tall` 12 |

## Launch: shared sheets

### Prompt 1: `opponent-moods` (themed)

The gnome, the opponent of every ordinary level. Its face changes with the moment of the game.

> A character sheet of one small cartoon gnome, drawn six times in a grid of three columns and two
> rows, each one separate with space around it. Only its head and shoulders: a round face, a big
> round nose, a short fluffy beard, and a tall pointed hat whose tip bends over to one side, so the
> whole gnome is about as wide as it is tall. It has two large round eyes with white eyeballs and
> dark pupils, and short eyebrows. A small flat oval shadow of pale moss-green hatching lies under
> each one. The six faces: happy with a wide smile; smug with heavy half-closed eyelids and a
> lopsided grin; worried with raised eyebrows and a wavy mouth; upset with a frown and one teardrop;
> surprised with round eyes and a small round open mouth; sulking with eyes looking aside and a flat
> wavy mouth. Drawn as clean ballpoint pen lines with straight parallel hatching for shading. Use
> only these colours: dark moss-green ink #182C13 for the hat, the outlines and the shoulders, pale
> moss-green #B9C49F for the beard, the shadow and the hatching, pale ember-orange #E3B693 for the
> nose, and white for the eyeballs. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `happy`, `smug`, `worried`, `upset`, `surprised`, `sulky` | `opponent_moods_happy.png` … `opponent_moods_sulky.png` |

### Prompt 2: `opponent-strengths` (themed)

The gnome's look for each computer strength, on the level card and above the board between moods.

**Attach:** `~/school25-sources/sixthstone/art/sheets/opponent-moods.png`, the sheet you kept from Prompt 1 (the
gnome's six moods). Add it to the same message as the prompt below, so the gnome looks the same.
Make Prompt 1 first if you don't have it yet.

> A character sheet of the same small cartoon gnome as in the attached sheet, drawn three times side
> by side, each one separate with space around it. Only its head and shoulders: a round face, a big
> round nose, a short fluffy beard and a tall pointed hat whose tip bends over to one side, two
> large round eyes with white eyeballs and dark pupils. A small flat oval shadow of pale moss-green
> hatching lies under each one. Left: relaxed and sleepy, eyes half closed, a soft smile, the hat
> drooping over one eye, a tiny lit candle in a holder beside it. Middle: calm and attentive, eyes
> wide open, a small confident smile. Right: sharp and focused, one eye looking through a small
> round magnifying glass, eyebrows pulled down, mouth a straight determined line. Drawn as clean
> ballpoint pen lines with straight parallel hatching for shading. Use only these colours: dark
> moss-green ink #182C13 for the hat, the outlines and the shoulders, pale moss-green #B9C49F for
> the beard, the shadow and the hatching, pale ember-orange #E3B693 for the nose, ember-orange ink
> #9E470A for the candle and the magnifying glass's handle, and white for the eyeballs. Transparent
> background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `sleepy`, `calm`, `sharp` | `opponent_strengths_sleepy.png`, `_calm.png`, `_sharp.png` |

### Prompt 3: `charms`

All seven charms on one sheet, so they match. They show on the level card, on the charm reveal
after a boss and on the Charms page. They must read at 48 dp: simple, bold shapes. The player's
charms are drawn in the player's ember.

**Attach:** `~/school25-sources/sixthstone/art/sheets/opponent-moods.png`, the sheet you kept from Prompt 1 (the
gnome's six moods). Add it to the same message as the prompt below, so the gnome charm looks
like the same gnome.

> A sheet of seven separate small doodles of magic charms, laid out in a loose grid with plenty of
> empty space between them, nothing touching or overlapping. Each one is a simple, bold shape that
> reads clearly when very small: a pair of small scissors cutting a short piece of thread, two cut
> ends curling away; a small glass jar with a cork and three fireflies inside, short straight lines
> around the jar for their light; a small gnome like the one in the attached sheet, full body,
> carrying a length of thread over its shoulder like a rope; a small magpie in flight with a short
> thread in its beak; a small round pebble, smooth with no spots, with a patch of moss on top; a
> small round owl asleep, eyes closed, with two small curled sleep swirls above it; two small
> squirrels sitting upright side by side, shoulders touching, their bushy tails curled up high
> behind their backs and not out to the sides, both holding up one big wooden spindle with thread
> wound on it between them at chest height, the pair fitting in a square. Drawn as clean ballpoint
> pen lines of even weight with round ends, shaded with straight parallel hatching, like doodles in
> the margin of a school notebook. The scissors, the jar, the gnome's hat and clothes, the magpie,
> the pebble, the owl and the squirrels in ember-orange ink #9E470A with pale ember-orange #E3B693
> hatching. The threads, the moss, the fireflies and the gnome's beard in dark moss-green ink
> #182C13 with pale moss-green #B9C49F hatching. White only for eyeballs. Use only these colours.
> Flat colours, no gradients, no glow. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `snip`, `firefly`, `gnome`, `magpie`, `pebble`, `snooze`, `twin_spin` | `charms_snip.png` … `charms_twin_spin.png` |

### Prompt 4: `chest`

The chest on the map and on the Chest note, the same in every world. The core has no chest picture
of its own (Pinfold's chest is Pinfold's), so Sixth Stone draws one.

> A sheet of separate small doodles, laid out in a row with plenty of empty space between them,
> nothing touching or overlapping: a small wooden treasure chest with metal corners, closed; the
> same chest open, with a soft burst of short straight lines above it. Drawn as clean ballpoint pen
> lines of even weight with round ends, shaded with straight parallel hatching, like doodles in the
> margin of a school notebook. The chests in ember-orange ink #9E470A with pale ember-orange #E3B693
> hatching, the metal corners and the burst in dark moss-green ink #182C13 with pale moss-green
> #B9C49F. Use only these four colours. Flat colours, no gradients. Transparent background. No paper
> texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `closed`, `open` | `chest_closed.png`, `chest_open.png` |

### Prompt 5: `icon-concept` (reference only, never shipped)

A starting point for the app icon. Under the core's rules a person redraws the icon as a vector,
and the draft and the final both get a reverse image search (Google Lens and TinEye). This sheet
stays in `docs/design/` as a reference, with its register row starting "Reference:".

> A square app icon concept on a plain warm kraft-paper background: an ember-orange pointed gnome hat
> with its tip bent to one side, sitting on top of a triangle made of three round ink dots joined by
> three straight pen lines. Bold, simple, centred, readable at a very small size. Drawn as clean
> ballpoint pen lines with straight parallel hatching. Use only ember-orange ink #9E470A, dark
> moss-green ink #182C13, pale ember-orange #E3B693 and pale moss-green #B9C49F on a warm kraft
> #EDE1C8 background. Flat colours, no gradients, no letters, no numbers, no signature.

| Picture names | Files |
| --- | --- |
| — | `docs/design/icon-concept.png` (not cut) |

## Launch: World 1, Mossy Meadow

### Prompt 6: `boss-world-1` (themed): Thistle, the hedgehog

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is a round hedgehog sitting up, its coat of short spines drawn as
> many small strokes, a pointed snout with a round nose, two small front paws, and a small
> ember-orange apple stuck on the spines on top of its head like a crown. Its face has two large
> round eyes with white eyeballs and dark pupils and thick angry eyebrows. A small flat oval shadow
> of pale moss-green hatching lies under it. Left: smug, eyes half closed, a wide toothy grin, paws
> folded on its belly. Middle: doing its trick, leaning forward, eyes wide, mouth open in a shout, a
> short piece of thread snapped in its paws, the two cut ends flying apart. Right: beaten, curled
> halfway into a ball and tilted to one side, eyes closed in two small curved lines, the apple
> rolling off. Drawn as clean ballpoint pen lines with straight parallel hatching for shading. Use
> only these colours: dark moss-green ink #182C13 for the hedgehog and the thread, pale moss-green
> #B9C49F for its belly, the shadow and the hatching, ember-orange ink #9E470A and pale ember-orange
> #E3B693 for the apple, and white for the eyeballs and the teeth. Transparent background. No paper
> texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_1_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 7: `map-world-1-nature`

> A sheet of separate small meadow doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a clover plant with three-leaf clovers; a soft
> round mound of moss; a group of three daisies; a fern frond; a ladybird; a snail with a spiral
> shell; a low rounded hedge; a gently rolling hill; a small fluffy cloud; three small grass tufts
> of different heights. Drawn as clean ballpoint pen lines of even weight with round ends, shaded
> with straight parallel hatching, like doodles in the margin of a school notebook. The clover, the
> moss, the fern, the snail, the hedge, the cloud and the grass in dark moss-green ink #182C13 with
> pale moss-green #B9C49F hatching. The daisies, the ladybird and the hill in ember-orange ink
> #9E470A with pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no
> gradients. Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `clover`, `moss`, `daisies`, `fern`, `ladybird`, `snail`, `hedge`, `hill`, `cloud`, `grass_tall`, `grass_short`, `grass_small` | `map_world_1_nature_clover.png` … |

### Prompt 8: `map-world-1-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a big hollow log lying on the ground under a low
> hedge, a dark round opening at one end, a small ember-orange pennant flag on a stick on top of it;
> the same log with the flag fallen on the ground beside it; a ring of six small standing stones
> seen from slightly above. Drawn as clean ballpoint pen lines of even weight with round ends,
> shaded with straight parallel hatching, like doodles in the margin of a school notebook. The logs,
> the hedges and the stones in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching.
> The flags in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use only these four
> colours. Flat colours, no gradients. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_1_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## Launch: World 2, Foggy Fen

### Prompt 9: `boss-world-2` (themed): Bog Wisp

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is a floating will-o'-the-wisp: a soft teardrop-shaped flame of dark
> moss-green ink, round at the bottom, its tip curling over to one side, with two small wispy arms.
> A tiny ember-orange lantern hangs from its curled tip like a crown. It is about as wide as it is
> tall. Its face has two large round eyes with white eyeballs and dark pupils and thick angry
> eyebrows. A small flat oval shadow of pale moss-green hatching lies under it. Left: smug, eyes
> half closed, a wide toothy grin, arms crossed. Middle: doing its trick, leaning forward, cheeks
> puffed, blowing out two small round clouds of fog drawn as curling swirls. Right: beaten, shrunk
> smaller and tilted to one side, its flame drooping, eyes closed in two small curved lines, the
> lantern slipping off its tip. Each wisp stands alone on the empty background, with no dark sky or
> marsh behind it. Drawn as clean ballpoint pen lines with straight parallel hatching for shading.
> Use only these colours: dark moss-green ink #182C13 for the wisp, pale moss-green #B9C49F for the
> fog clouds, the shadow and the hatching, ember-orange ink #9E470A and pale ember-orange #E3B693
> for the lantern, and white for the eyeballs and the teeth. Transparent background. No paper
> texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_2_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 10: `map-world-2-nature`

> A sheet of separate small marsh doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a clump of tall reeds and cattails; three lily pads
> with a small frog sitting on one; a heron standing on one leg; a bare crooked dead tree; two
> curling swirls of fog; a dragonfly; a clump of marsh grass; a small rowing boat half hidden in
> reeds. Drawn as clean ballpoint pen lines of even weight with round ends, shaded with straight
> parallel hatching, like doodles in the margin of a school notebook. The reeds, the lily pads, the
> heron, the dead tree, the fog swirls and the marsh grass in dark moss-green ink #182C13 with pale
> moss-green #B9C49F hatching. The frog, the dragonfly and the boat in ember-orange ink #9E470A with
> pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `reeds`, `lily_frog`, `heron`, `dead_tree`, `fog_big`, `fog_small`, `dragonfly`, `marsh_grass`, `boat` | `map_world_2_nature_reeds.png` … |

### Prompt 11: `map-world-2-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a small crooked wooden hut standing on four stilts
> in still water, a pointed roof, one round window, two curling swirls of fog around its stilts and
> an ember-orange pennant flag on the roof; the same hut with the fog gone and the flag fallen; a
> short wooden boardwalk of planks leading over the water. Each doodle stands alone on the empty
> background. Drawn as clean ballpoint pen lines of even weight with round ends, shaded with
> straight parallel hatching, like doodles in the margin of a school notebook. The huts, the water,
> the fog and the boardwalk in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching.
> The flags and the hut roofs in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching.
> Use only these four colours. Flat colours, no gradients. Transparent background. No paper texture,
> no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_2_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## Launch: World 3, Mushroom Hollow

### Prompt 12: `boss-world-3` (themed): the Gnome Gang

The ordinary gnome's three big brothers. The three gnomes of each pose touch, so they cut as one
picture.

**Attach:** `~/school25-sources/sixthstone/art/sheets/opponent-moods.png`, the sheet you kept from Prompt 1 (the
gnome's six moods). Add it to the same message as the prompt below, so the Gnome Gang look like
the gnome's bigger brothers.

> A character sheet of three cartoon gnomes of the same kind as in the attached sheet, but older and
> bigger, drawn as one group three times side by side, each group separate with space around it. In
> each group the three gnomes stand shoulder to shoulder, touching, the middle one a little taller.
> Each has an ember-orange pointed hat worn like a crown, a big round nose, a fluffy beard, a short
> round body and two small hands. Their faces have large round eyes with white eyeballs and dark
> pupils and thick angry eyebrows. Each group is about as wide as it is tall. A small flat oval
> shadow of pale moss-green hatching lies under each group. Left: smug, eyes half closed, wide
> toothy grins, arms folded. Middle: doing their trick, two of them carrying one long thread between
> them like a rope, the third pointing ahead with its mouth open in a shout. Right: beaten, tumbled
> in a heap, eyes closed in small curved lines, their ember-orange hats slipping off. Drawn as clean
> ballpoint pen lines with straight parallel hatching for shading. Use only these colours: dark
> moss-green ink #182C13 for the gnomes' bodies, outlines and the thread, pale moss-green #B9C49F
> for the beards, the shadows and the hatching, ember-orange ink #9E470A and pale ember-orange
> #E3B693 for the hats and the noses, and white for the eyeballs and the teeth. Transparent
> background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_3_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 13: `map-world-3-nature`

> A sheet of separate small woodland doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a group of three toadstools of different heights
> with spotted caps; a cluster of round puffballs; an old tree stump with rings on top; three
> acorns; a round beetle; a small lantern hanging from a bent stick; a small pile of fallen leaves;
> one tiny toadstool. Drawn as clean ballpoint pen lines of even weight with round ends, shaded with
> straight parallel hatching, like doodles in the margin of a school notebook. The puffballs, the
> stump, the acorns, the beetle, the stick and the leaves in dark moss-green ink #182C13 with pale
> moss-green #B9C49F hatching. The toadstool caps, the tiny toadstool and the lantern in
> ember-orange ink #9E470A with pale ember-orange #E3B693 hatching; the toadstool stems in moss
> green. Use only these four colours. Flat colours, no gradients. Transparent background. No paper
> texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `toadstools`, `puffballs`, `stump`, `acorns`, `beetle`, `lantern`, `leaves`, `toadstool_small` | `map_world_3_nature_toadstools.png` … |

### Prompt 14: `map-world-3-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a house made from one big toadstool, a round wooden
> door and a small round window in its stem, a spotted cap for a roof, an ember-orange pennant flag
> on top of the cap; the same toadstool house with its door open and the flag fallen; a fairy ring
> of tiny mushrooms in a circle on the grass. Drawn as clean ballpoint pen lines of even weight with
> round ends, shaded with straight parallel hatching, like doodles in the margin of a school
> notebook. The stems, the doors, the windows, the grass and the tiny mushrooms' stems in dark
> moss-green ink #182C13 with pale moss-green #B9C49F hatching. The caps, the tiny mushrooms' caps
> and the flags in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use only these
> four colours. Flat colours, no gradients. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_3_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## Launch: World 4, Windy Willows

### Prompt 15: `boss-world-4` (themed): Magpie

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is a plump round magpie standing on two thin legs, a long straight
> tail, dark feathers on its head, back and wings and pale feathers on its belly, and an ember-orange
> bottle cap worn on its head like a crown. It is about as wide as it is tall. Its face has two
> large round eyes with white eyeballs and dark pupils and thick angry eyebrows, and a short pointed
> beak. A small flat oval shadow of pale moss-green hatching lies under it. Left: smug, eyes half
> closed, chest puffed out, a wing folded across its belly. Middle: doing its trick, wings spread
> wide, beak open in a shout, a short thread dangling from its beak and another from one foot.
> Right: beaten, sitting down tilted to one side, feathers ruffled, eyes closed in two small curved
> lines, the bottle cap slipping off. Drawn as clean ballpoint pen lines with straight parallel
> hatching for shading. Use only these colours: dark moss-green ink #182C13 for the dark feathers,
> the beak, the legs and the threads, pale moss-green #B9C49F for the belly, the shadow and the
> hatching, ember-orange ink #9E470A and pale ember-orange #E3B693 for the bottle cap, and white for
> the eyeballs. Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_4_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 16: `map-world-4-nature`

> A sheet of separate small riverside doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a large weeping willow tree with long hanging
> branches; a small weeping willow; a diamond-shaped kite with a tail of small bows; three leaves
> blowing in the wind; two curling swirls of wind; a weathervane with an arrow on a pole; a
> dandelion clock with a few seeds flying off; a short bend of a river with ripples; a single
> feather. Drawn as clean ballpoint pen lines of even weight with round ends, shaded with straight
> parallel hatching, like doodles in the margin of a school notebook. The willows, the wind swirls,
> the dandelion, the river and the feather in dark moss-green ink #182C13 with pale moss-green
> #B9C49F hatching. The kite, the blowing leaves and the weathervane in ember-orange ink #9E470A
> with pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `willow`, `willow_small`, `kite`, `leaves`, `wind_big`, `wind_small`, `weathervane`, `dandelion`, `river`, `feather` | `map_world_4_nature_willow.png` … |

### Prompt 17: `map-world-4-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a big untidy nest of twigs high in the top of a
> willow tree, a few small shiny trinkets in it (a button, a ring, a key), an ember-orange pennant
> flag sticking out of the nest; the same nest with the trinkets scattered on the ground below and
> the flag fallen; a small arched wooden footbridge over a stream. Drawn as clean ballpoint pen
> lines of even weight with round ends, shaded with straight parallel hatching, like doodles in the
> margin of a school notebook. The trees, the nests, the stream and the bridge in dark moss-green
> ink #182C13 with pale moss-green #B9C49F hatching. The flags and the trinkets in ember-orange ink
> #9E470A with pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no
> gradients. Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_4_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## After launch: World 5, Stony Brook

### Prompt 18: `boss-world-5` (themed): Mossback, the troll

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is a squat round troll covered in moss drawn as small curly strokes,
> a few small flat stones on its back, big hands, a wide flat nose, and a small ember-orange flower
> growing from the moss on its head like a crown. It is about as wide as it is tall. Its face has
> two large round eyes with white eyeballs and dark pupils and thick angry eyebrows. A small flat
> oval shadow of pale moss-green hatching lies under it. Left: smug, eyes half closed, a wide toothy
> grin, hands on its belly. Middle: doing its trick, leaning forward, mouth open in a shout,
> dropping two small pebbles from its raised hands. Right: beaten, slumped and tilted to one side,
> eyes closed in two small curved lines, the flower drooping and falling off. Drawn as clean
> ballpoint pen lines with straight parallel hatching for shading. Use only these colours: dark
> moss-green ink #182C13 for the troll and the pebbles, pale moss-green #B9C49F for the moss, the
> shadow and the hatching, ember-orange ink #9E470A and pale ember-orange #E3B693 for the flower,
> and white for the eyeballs and the teeth. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_5_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 19: `map-world-5-nature`

> A sheet of separate small brookside doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a group of rounded river stones; a short band of
> flowing stream with ripples; a jumping fish with a small splash; a wooden water wheel; a cairn of
> stacked flat stones; an otter floating on its back; a rock with a patch of moss; a small waterfall
> over two rocks. Drawn as clean ballpoint pen lines of even weight with round ends, shaded with
> straight parallel hatching, like doodles in the margin of a school notebook. The stones, the
> stream, the cairn, the mossy rock and the waterfall in dark moss-green ink #182C13 with pale
> moss-green #B9C49F hatching. The fish, the water wheel and the otter in ember-orange ink #9E470A
> with pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `stones`, `stream`, `fish`, `water_wheel`, `cairn`, `otter`, `mossy_rock`, `waterfall` | `map_world_5_nature_stones.png` … |

### Prompt 20: `map-world-5-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: an old arched stone bridge over a stream, a dark
> cave opening under it, an ember-orange pennant flag on the top of the arch; the same bridge with
> the flag fallen; a line of stepping stones across a stream. Drawn as clean ballpoint pen lines of
> even weight with round ends, shaded with straight parallel hatching, like doodles in the margin of
> a school notebook. The bridges, the streams and the stepping stones in dark moss-green ink #182C13
> with pale moss-green #B9C49F hatching. The flags in ember-orange ink #9E470A with pale
> ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_5_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## After launch: World 6, Moonlit Glade

### Prompt 21: `boss-world-6` (themed): Sleepy Owl

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is a fluffy round owl with two small ear tufts, short wings and a
> small hooked beak, wearing an ember-orange nightcap with a bobble like a crown. It is about as wide
> as it is tall. Its face has two large round eyes with white eyeballs and dark pupils and thick
> angry eyebrows. A small flat oval shadow of pale moss-green hatching lies under it. Left: smug,
> eyes half closed and sleepy, a wide sly smile under its beak. Middle: doing its trick, pretending
> to sleep with one eye open and peeking, two small curled sleep swirls floating above it. Right:
> beaten, toppled backwards and tilted to one side, eyes closed in two small curved lines, the
> nightcap slipping off. Each owl stands alone on the empty background, with no night sky behind it.
> Drawn as clean ballpoint pen lines with straight parallel hatching for shading. Use only these
> colours: dark moss-green ink #182C13 for the owl, pale moss-green #B9C49F for its chest, the sleep
> swirls, the shadow and the hatching, ember-orange ink #9E470A and pale ember-orange #E3B693 for
> the nightcap, and white for the eyeballs. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_6_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 22: `map-world-6-nature`

> A sheet of separate small night-woodland doodles, laid out in a loose grid with plenty of empty
> space between them, nothing touching or overlapping: a crescent moon; two five-pointed stars side
> by side; four small twinkling stars drawn as short crosses; a moth with round spotted wings; a fox
> curled up asleep; a stem of bell-shaped flowers; a tall pine tree; a single owl feather. Each
> doodle stands alone on the empty background, with no dark sky behind it. Drawn as clean ballpoint
> pen lines of even weight with round ends, shaded with straight parallel hatching, like doodles in
> the margin of a school notebook. The moon, the twinkling stars, the moth, the pine and the feather
> in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching. The two stars, the fox and
> the bell flowers in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use only
> these four colours. Flat colours, no gradients. Transparent background. No paper texture, no
> letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `moon`, `stars`, `twinkles`, `moth`, `fox`, `bell_flowers`, `pine`, `feather` | `map_world_6_nature_moon.png` … |

### Prompt 23: `map-world-6-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: an old hollow oak tree with a round owl hole high
> in its trunk and an ember-orange pennant flag on its top branch; the same oak with the flag fallen;
> a lantern on a wooden post in a small clearing. Each doodle stands alone on the empty background,
> with no dark sky behind it. Drawn as clean ballpoint pen lines of even weight with round ends,
> shaded with straight parallel hatching, like doodles in the margin of a school notebook. The oaks,
> the post and the clearing in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching.
> The flags and the lantern in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use
> only these four colours. Flat colours, no gradients. Transparent background. No paper texture, no
> letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_6_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## After launch: World 7, Twin Oaks

### Prompt 24: `boss-world-7` (themed): the Twin Squirrels

The two squirrels of each pose touch, so they cut as one picture.

> A character sheet of two cartoon squirrels drawn as one pair three times side by side, each pair
> separate with space around it. In each pair the two squirrels sit side by side, touching, their
> big bushy tails curling up behind them, each wearing an ember-orange acorn cap like a crown. Each
> pair is about as wide as it is tall. Their faces have large round eyes with white eyeballs and
> dark pupils and thick angry eyebrows, and two big front teeth. A small flat oval shadow of pale
> moss-green hatching lies under each pair. Left: smug, eyes half closed, wide toothy grins, arms
> folded. Middle: doing their trick, both leaning forward and pointing, each holding one short
> thread, mouths open in a shout. Right: beaten, tangled together in their tails and tilted to one
> side, eyes closed in small curved lines, the acorn caps slipping off. Drawn as clean ballpoint pen
> lines with straight parallel hatching for shading. Use only these colours: dark moss-green ink
> #182C13 for the squirrels and the threads, pale moss-green #B9C49F for their bellies, the shadows
> and the hatching, ember-orange ink #9E470A and pale ember-orange #E3B693 for the acorn caps, and
> white for the eyeballs and the teeth. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_7_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 25: `map-world-7-nature`

> A sheet of separate small oak-wood doodles, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a big round oak tree; a sprig of three oak leaves;
> a rope swing with a plank seat hanging from a branch; a short wooden ladder; a pile of nuts; a
> pine cone; a wooden bucket on a rope. Drawn as clean ballpoint pen lines of even weight with round
> ends, shaded with straight parallel hatching, like doodles in the margin of a school notebook. The
> oak tree, the swing, the ladder and the pine cone in dark moss-green ink #182C13 with pale
> moss-green #B9C49F hatching. The oak leaves, the nuts and the bucket in ember-orange ink #9E470A
> with pale ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `oak`, `oak_leaves`, `swing`, `ladder`, `nuts`, `pine_cone`, `bucket` | `map_world_7_nature_oak.png` … |

### Prompt 26: `map-world-7-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: two oak trees side by side joined by a rope bridge,
> a small treehouse in one of them and an ember-orange pennant flag on the treehouse roof; the same
> two oaks with the flag fallen; a tree trunk with a small arched door in a knot-hole. Drawn as
> clean ballpoint pen lines of even weight with round ends, shaded with straight parallel hatching,
> like doodles in the margin of a school notebook. The trees, the rope bridges, the treehouses and
> the door in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching. The flags and the
> treehouse roofs in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use only
> these four colours. Flat colours, no gradients. Transparent background. No paper texture, no
> letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_7_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## After launch: World 8, The Heartwood

### Prompt 27: `boss-world-8` (themed): the Sixth Stone

> A character sheet of one cartoon creature, drawn three times side by side, each one separate with
> space around it. The creature is an ancient standing stone, rounded on top, with a calm face
> carved into it, a few cracks, small patches of moss, a few simple carved spirals and lines (no
> letters, no runes), and a ring of small ember-orange flowers around its top like a crown. It is
> about as wide as it is tall. Its face has two large round eyes with white eyeballs and dark pupils
> and heavy stone eyebrows. A small flat oval shadow of pale moss-green hatching lies under it.
> Left: smug, eyes half closed, a faint knowing smile. Middle: thinking hard, eyes wide, its carved
> spirals drawn with thicker ink, two small stones floating beside it. Right: beaten, a crack
> running down its middle, tilted to one side, eyes closed in two small curved lines, the flowers
> falling off. Drawn as clean ballpoint pen lines with straight parallel hatching for shading. Use
> only these colours: dark moss-green ink #182C13 for the stone, pale moss-green #B9C49F for the
> moss, the shadow and the hatching, ember-orange ink #9E470A and pale ember-orange #E3B693 for the
> flowers, and white for the eyeballs. Transparent background. No paper texture, no letters, no
> numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `smug`, `attacking`, `beaten` | `boss_world_8_smug.png`, `_attacking.png`, `_beaten.png` |

### Prompt 28: `map-world-8-nature`

> A sheet of separate small ancient-forest doodles, laid out in a loose grid with plenty of empty
> space between them, nothing touching or overlapping: a tangle of giant tree roots; a huge ancient
> tree with a wide trunk; a tall standing stone carved with a spiral; a cluster of tall thin
> mushrooms; a trailing stem of ivy; a fallen log with moss; a small bush with round berries. Drawn
> as clean ballpoint pen lines of even weight with round ends, shaded with straight parallel
> hatching, like doodles in the margin of a school notebook. The roots, the tree, the stone, the ivy
> and the log in dark moss-green ink #182C13 with pale moss-green #B9C49F hatching. The mushrooms
> and the berry bush in ember-orange ink #9E470A with pale ember-orange #E3B693 hatching. Use only
> these four colours. Flat colours, no gradients. Transparent background. No paper texture, no
> letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `roots`, `ancient_tree`, `spiral_stone`, `mushrooms`, `ivy`, `log`, `berries` | `map_world_8_nature_roots.png` … |

### Prompt 29: `map-world-8-places`

> A sheet of separate small doodles of places, laid out in a loose grid with plenty of empty space
> between them, nothing touching or overlapping: a giant hollow tree with a wide opening, a small
> ring of standing stones inside it and an ember-orange pennant flag on its top; the same tree with
> the flag fallen; an archway formed by two tree roots arching over a path. Drawn as clean ballpoint
> pen lines of even weight with round ends, shaded with straight parallel hatching, like doodles in
> the margin of a school notebook. The trees, the stones, the roots and the path in dark moss-green
> ink #182C13 with pale moss-green #B9C49F hatching. The flags in ember-orange ink #9E470A with pale
> ember-orange #E3B693 hatching. Use only these four colours. Flat colours, no gradients.
> Transparent background. No paper texture, no letters, no numbers, no signature.

| Picture names, in order | Files |
| --- | --- |
| `lair`, `lair_beaten`, `start` | `map_world_8_places_lair.png`, `_lair_beaten.png`, `_start.png` |

## Checklist

| # | Sheet | Themed | For |
| --- | --- | --- | --- |
| 1 | `opponent-moods` | Yes | Launch |
| 2 | `opponent-strengths` | Yes | Launch |
| 3 | `charms` | No | Launch |
| 4 | `chest` | No | Launch |
| 5 | `icon-concept` | No | Launch, reference only |
| 6–8 | `boss-world-1`, `map-world-1-nature`, `map-world-1-places` | Boss only | Launch |
| 9–11 | `boss-world-2`, `map-world-2-nature`, `map-world-2-places` | Boss only | Launch |
| 12–14 | `boss-world-3`, `map-world-3-nature`, `map-world-3-places` | Boss only | Launch |
| 15–17 | `boss-world-4`, `map-world-4-nature`, `map-world-4-places` | Boss only | Launch |
| 18–20 | `boss-world-5`, `map-world-5-nature`, `map-world-5-places` | Boss only | After launch |
| 21–23 | `boss-world-6`, `map-world-6-nature`, `map-world-6-places` | Boss only | After launch |
| 24–26 | `boss-world-7`, `map-world-7-nature`, `map-world-7-places` | Boss only | After launch |
| 27–29 | `boss-world-8`, `map-world-8-nature`, `map-world-8-places` | Boss only | After launch |
