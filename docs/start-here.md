# Sixth Stone: start here

Sixth Stone is a future Android game built on the paper-and-pencil game *Sim*: two players take
turns drawing lines between six points, and whoever closes a triangle in their own colour loses.
It is the second game in a series of paper games, after Pinfold (*Dots*). Every game in the series
is built on one shared core, which Pinfold's repository builds after Pinfold's launch, as G-30's
plan says ([`docs/series/`](https://github.com/Pavelya/dots/tree/main/docs/series) there). The core brings everything
any paper game needs. Sixth Stone adds only what is Sim's: the rules, the computer opponent, the
charms, the worlds and levels, its own look, the pictures and the sounds.

This repository is Sixth Stone's workspace until the series repository exists. Then everything in
it moves there ([Where this repository fits](#where-this-repository-fits)).

Read this page whole before planning anything. The order of the tasks is the tracker page
([The tasks](#the-tasks)); the session rules are in `CLAUDE.md`.

## Background

Three documents came before this page. This page wins wherever they disagree.

| Document | What to take from it | What to ignore |
| --- | --- | --- |
| [Design Solution](https://claude.ai/artifact/2m1AmehcNFonHGjaAQAoQY) | Rules (section 3), solver and AI measurements (4), charm measurements (5), worlds and bosses (6), the first five minutes (7), the reference solver (appendix B) | The "animated film" direction (8), painted art and rigs (9, 10, 13), the libGDX engine (14), adaptive music layers (11) |
| [Discovery review](https://claude.ai/artifact/2UMQA2Xb1whFvjP8dLtRSc) | The game-design gaps in section 3, which this page settles | The art pipeline and libGDX issues, which no longer apply |
| [Pinfold](https://github.com/Pavelya/dots) | How the work runs: `CLAUDE.md`, task cards, decision records, the asset register, the POC gate | Dots rules and Dots levels |

The first two links are private claude.ai artifacts. Open them with the Artifact tool (`read`), not
a web fetch.

Sixth Stone's own design pages, in this repository:

| Page | What it holds |
| --- | --- |
| [`design/worlds.md`](design/worlds.md) | The 8 worlds, what each brings, the map, the board themes, and the shopping list of pictures and sounds |
| [`design/illustrations.md`](design/illustrations.md) | The ChatGPT prompt for every picture sheet, and the name of every file it becomes |
| [`design/sound.md`](design/sound.md) | The Suno prompts for every music track and source sound, the sounds made in code, and the file names |
| [`design/motion.md`](design/motion.md) | How every moment on the game screen moves, when each sound starts, and what shows with animations removed |

## Where this repository fits

All games of the series live in one repository: the core in one folder, each game in its own.
Each game's `app` folder is a complete Android app with its own permanent app ID, so each game is
built, signed and released on its own.

```
dots/                        the series repository: Pinfold's, which keeps its name
  core/                      the shared engine: turns, computer opponent, campaign, map, shop,
                             ads, sound, motion, tutorial
  games/
    pinfold/
      engine/                Dots rules and its computer opponent
      app/                   the Pinfold app
    sixthstone/
      engine/                Sim rules, solver, charms: the code this repository starts
      app/                   the Sixth Stone app
      docs/                  this page and the design pages
  docs/                      the series' own decisions
```

### The order of work

1. **Now, here.** Sixth Stone's rules, solver and computer opponent (G-01 to G-04) are plain Kotlin
   with no Android code, like Pinfold's engine, so they don't need the core. They are built in
   this repository, shaped like Pinfold's `engine` and `cli` modules, so they move over unchanged.
   The decisions that need no code (name, audience, look) are settled here too.
2. **Pinfold launches as it is.** Its repository is not restructured before launch.
3. **The split, after Pinfold's launch.** Once Pinfold is on Google Play (R-07) and the owner
   says go (X-26), Pinfold's repository is split into `core/` and `games/pinfold/`, one small
   pull request at a time (Pinfold's F-19 to R-18). Pinfold keeps building and releasing at every
   step, and Q-19 releases it from the new layout. The repository keeps its name.
4. **Sixth Stone moves in (Pinfold's F-23).** This repository's engine, CLI, docs and decisions
   move to `games/sixthstone/` with their history, and F-24 carries the open cards over. A-58 adds
   points joined by lines to the core.
5. **Sixth Stone's app is built on the core** in the series repository: the board view (A-01),
   the first build (A-59), then the campaign. R-19 archives this repository (read-only, not
   deleted); R-20 to R-22 bring Sixth Stone's accounts, privacy pages, closed test and launch.

Until the move, work on the core or on the move itself is carded in Pinfold's repository, never
here.

### Releases

- **Build one game:** `./gradlew :games:sixthstone:app:bundleRelease` builds only Sixth Stone and
  the core it uses.
- **Release one game:** each game has its own tag prefix (Pinfold's X-27 and R-18 set it). A tag
  such as `sixthstone-v0.2.0` makes CI build
  Sixth Stone and upload it to Sixth Stone's listing in Play Console; `pinfold-v1.3.0` does the same
  for Pinfold. Pinfold's `v*` tags (its decision 0031) gain the game's name.
- **Each game keeps its own** version numbers, signing key, store listing, release notes and issue
  label (`game:sixthstone`).
- **Every pull request runs every game's tests,** so a core change made for one game can't quietly
  break another.
- **Google Play:** one developer account, one app per game. Store listing, Data safety, age
  rating, ads setup and the app signing key are per app. Whether the privacy policy and terms
  are one page for every game or one per game is Pinfold's R-16.

## The game in one paragraph

Sixth Stone is Sim on 4 to 7 points ("stones"), drawn in ink on paper. Solo play is a campaign of
worlds in an enchanted forest: each world teaches one new idea and ends with an announced boss, a
forest trickster whose trick becomes the player's next charm. Two people can play on one phone. A
daily puzzle comes every day. It works like every game in the series, because it uses the same
core: its screens, motion rules, shop and release pipeline. It looks like itself: its own paper
and inks, its own characters, its own signature moments and its own music.

## Shared with the series, owned by Sixth Stone

The series shares how the games work. Each game owns how it looks, sounds and feels. A player who
knows Pinfold should feel at home in Sixth Stone, but never think it's Pinfold with a new board.

**The series shares:** pen on paper as the medium; the motion rules (a tap finishes the animation,
nothing moves for more than 5 seconds, Remove animations shows each end state); how the screens
are laid out and flow; the sound rules; the money rules (cosmetics only, every one earnable;
boosters never sold; ads only where the player asks); accessibility; a small studio mark.

**Sixth Stone owns:**

| Part | Sixth Stone's |
| --- | --- |
| Paper and inks | Warm kraft paper; ember and moss inks ([decision 0003](decisions/0003-look-moss-and-ember.md)). The core's picture script recolours every sheet into them |
| Medium | Thread and ink: lines are spun like thread, not ruled |
| Cast | The gnome and the forest tricksters ([`design/worlds.md`](design/worlds.md)) |
| Board frame | The boss across a round board, like a duel, not a photo above a grid |
| Signature moments | A line spun out like thread; a closed triangle cracking and being scribbled out; the sixth stone waking, in the tutorial and in World 8's boss fight |
| Boosters | Charms from Sim's own rule: owning a line is bad, so the best charms shed your own lines ([Charms](#charms)) |
| Music | Cozy folk fantasy: harp, flute, pizzicato ([`design/sound.md`](design/sound.md)) |
| Source sounds | Pen strokes, a scribble, scissors, wings |

The core gives booster mechanics (inventory, preview, confirm, the reasons a booster can't be used,
the boss's announcement, chest drops), never booster ideas. What each charm does comes from Sim's rules.

## What the core gives and what Sim adds

The core treats a game's rules as a closed box: it never reads a board, a point or a line. It asks
the game whose turn it is, which moves are legal, what a move does, what each side sees and how the
game ended. The core is made of two things, both defined in Pinfold's
[`docs/series/shared-core.md`](https://github.com/Pavelya/dots/blob/main/docs/series/shared-core.md):

- **Shared parts**, which every game uses and no game may change once a second game ships: sides,
  the turn, a move, the game state and the views, the result, the game record, a match, the
  opponent, the level format, a level's end, the board view's frame, the look object and the
  saved data.
- **Places for additions**, where the core grows without touching a shared part: board shapes (B),
  ways to pick a move (I), kinds of opponent (O), kit parts that some games use (K), the opponent's
  place and result extras. Sixth Stone adds three of them: **B2** (points with lines between chosen
  pairs), **I2** (a move picked from one point to another, by drag or two taps) and **O2** (an
  exact solver with a best-move share).

The table follows the write-up's answer for each row ("Sixth Stone's table, row by row").

| Area | From the core | Core part or place | Sim adds in `games/sixthstone/` |
| --- | --- | --- | --- |
| Game look | Everything outside the board that a cosmetic never changes: paper, text inks, fonts, the two sides' inks by role, the danger highlight, the board frame, the opponent's place, the map's inks, the pictures' inks, brand marks, sounds and music | The look object (`GameLook`) | Moss and Ember ([decision 0003](decisions/0003-look-moss-and-ember.md)) as its `GameLook` |
| Rules | Sides; the turn (one side, the same side again, or over); each move stored as its text; the game record and its replay; undo, by keeping every state; the game log | Sides, the turn, a move, the game record, the saved data | The game state and each side's view: points, lines, the triangle check, pebbles, fog, draws (4 and 5 points, or with pebbles); Twin Spin and Firefly as a side moving again; the move's text (`0-3`, `snip:0-3`) |
| Computer opponent | Thinking off the main thread, with a clock (a time limit and "stop now") and a shown thinking time; the computer chooses from its own view; a level names a strength step | The opponent; O2 | The exact solver; the best-move-share dial as its ladder of strength steps; varied moves drawn from its own seed; holding out; charm use |
| Match | Best of N, who starts each round, what a draw does | A match | Best of 3 for bosses and two players; a draw replays the round; who starts by round |
| Campaign | Worlds, the level file's syntax and its core keys, a level's end (passed or failed, 0 to 3 stars, boosters used), the star frame, titles, chests; boosters: ids, inventory, "used never comes back", the reasons one can't be used, the boss's announcement; the boss's rule name and faces | The level format, a level's end; kit: campaign, boosters, chests | Sim's level keys ([Level fields](#level-fields)); the 7 charms as boosters; missions and the star rule; what each boss does and the target its announcement marks |
| Bench and checker | Runs every game's stand-ins against every level in CI; proves every level and puzzle | Kit: difficulty bench, puzzle checker | The stand-ins (weak, average, strong), the proof that a level can be won, the puzzle checker's rule (G-19) |
| Daily puzzle | Day clock, streak, daily progress, the daily record, sharing with the game's name; a daily source that is a list in order from a first day | Kit: daily puzzle sources | The puzzle search in the CLI and the list it makes; there is no generator on the phone |
| Tutorial | The step note, the pointing hand, how a step is shown | Kit: tutorial steps | Sim's four lessons and the first Snip, as code: steps are worked out from the position, not written as data |
| Board view | The game screen around one board area: top row, opponent's place, tally, tool bar, notes; paper, inks and themes from the look; points with lines between chosen pairs; picking a move from point to point | The board view's frame; B2; I2 | The points on a circle and how Sim draws its board: lines spun like thread, danger lines, fogged lines, pebbles, the boss's mark |
| Motion | Clocks, timed easing, "a tap finishes the animation", Remove animations | The series' motion rules, in `core:app` | Line drawn, danger line, snap, the charm moments |
| Sound and touch | Audio state, sound pool, music fades, vibration rules | The look object's sounds and music, in `core:app` | Sim's board sounds and the world music |
| Screens | Map, level card, notes, result, settings, stats, shop, choice pages, loading, the rules page's frame | The screens, in `core:app`; result extras | The rules page's pages; stats' own totals; "Why did I lose?" on the result |
| Money | Shop, Play Billing, rewarded ads, age, analytics, consent | Shop, ads, age, analytics, in `core:app` | Its products and ad unit IDs; Sim's cosmetics (piece styles and line effects) |
| Release and quality | CI that runs every game's tests and screenshots, the shared test kit for rules, the asset register, the store pipeline, crash reports, analytics, the release workflow per game | Releases per game | Its app ID, Firebase project, Play listing, upload key, privacy page and release tag; its store listing |

**Where this page differs from the write-up.** The write-up names O2 as "an exact solver with a
best-move share" in the core. Here O2 is only the frame around a solver: an opponent that takes
the best move with a given share and another move otherwise, within the core's clock. Sim's solver
stays Sim's, because its speed on 7 points comes from Sim's own board as bit masks and its
relabelling ([`engine.md`](engine.md)). A later game that solves itself brings its own solver to
the same frame.

If the core lacks something Sim needs, the fix goes into `core/` in its own pull request, never
into a copy inside `games/sixthstone/`. Until the move, a task here notes the gaps it finds in its
pull request and in a comment on Pinfold's F-19, which turns each gap into a core card.

## Rules

These are the rules of Sim, settled where the design doc left gaps.

### The board

| Points | Lines | Can it end in a draw? | Used for |
| --- | --- | --- | --- |
| 4 | 6 | Yes | Tutorial lessons 1 and 2 |
| 5 | 10 | Yes; perfect play draws | Tutorial lesson 3, World 1, boss rounds |
| 6 | 15 | Only with pebbles | The standard board |
| 7 | 21 | Only with pebbles | Later worlds, free play |

- Points sit on a regular polygon, numbered clockwise from the top, starting at 0.
- Every pair of points has one possible line. A line is the pair (a, b) with a < b. Its index is
  its place in the order (0,1), (0,2) … (0,n−1), (1,2) … (n−2,n−1).
- Only triangles whose three corners are points count. Lines that cross on screen make no corners.

### A turn

- On your turn you do exactly one thing: draw one free line in your colour, or use one charm. The
  Firefly is the only charm that does not use up your turn.
- You lose the moment a line you draw closes a triangle of your own colour.
- A player with no safe line left must still draw one, and lose, unless they hold a charm they can
  use.
- If every free line is drawn and nobody has closed a triangle, the game is a draw. This can
  happen on 4 and 5 points, and on 6 and 7 points once pebbles are on the board. Without pebbles,
  a game on 6 or more points always ends with a closed triangle.
- A draw counts the same on every board: the level's `drawCountsAsPass` decides whether it
  passes, and in a best of 3 the round is replayed.
- On 6 points the second player wins with perfect play. So each level sets who starts.
  Two players on one phone swap the starter every game and play best of 3.

### Settled gaps

| Question | Rule |
| --- | --- |
| What does a draw count as in a best of 3? | The round is replayed. A boss fight can't end in a draw |
| What does a draw with pebbles count as? | The same as a draw on 5 points. A tie-break by lines owned can't work: once every line is drawn, each side's count depends only on who started and how many pebbles there are |
| Can the player see their own fogged lines? | Yes. Fog hides only the opponent's lines: the player sees a grey pencil line with no owner |
| Does the danger warning see through fog? | No. It warns only about triangles the player can see. Otherwise it would give the fog away |
| Is a charm used up? | Yes. A used charm never comes back, as for Pinfold's boosters. Stars, chests and boss wins give new ones |
| What does "a level can be won" mean? | The player has a winning strategy against the boss at full strength (best move every time), with the charms they can own by then. Fog levels are proved with the fog lifted, and pass only if the simulated players pass them too |
| How do you pick a line? | Drag from one point to another, or tap two points. Tapping the line itself isn't used: on 7 points too many lines cross near the centre |

### Special lines

- **Pebble:** a free line blocked by a pebble. It belongs to nobody, can't be drawn or moved, and
  never counts toward a triangle. Pebbles can make a draw possible on 6 and 7 points
  ([Pebbles and draws](#pebbles-and-draws)).
- **Fogged line:** a drawn opponent's line whose owner is hidden from the player until the round
  ends. The rules don't change.

## The solver and the computer

The 6-point game is small enough to solve exactly. The computer, the hints, the level checks and
the daily puzzles all use one solver.

### Measured facts

These come from the reference solver ([Appendix](#appendix-the-reference-solver)). The review
re-ran it and confirmed the 6-point result and the 1,350,022 reachable positions. The 7-point row
is from [decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md). They are
facts, and tests pin them.

| Board | Lines | Perfect-play result | Positions searched | Time (Python) |
| --- | --- | --- | --- | --- |
| 5 points | 10 | Draw | 10,758 | 0.04 s |
| 6 points | 15 | Second player wins | 112,096 | 0.47 s |
| 7 points | 21 | Second player wins | 10,355,867 | 73 s |

- On 6 points, 1,350,022 positions can be reached when both players avoid closing their own
  triangle. On 7 points, 359,421,531.
- With perfect play the first player loses on the last line on 6 points, and on the 19th line of
  21 on 7 points.
- A game between two careful random players lasts 12.6 lines on average.

### What to build

- **6 points: a search during play, not a table**
  ([decision 0007](decisions/0007-six-point-table.md)). The folded solver keeps one entry for all
  720 renumberings of the points, so the whole 6-point game is 2,250 positions: about 20 ms for the
  computer's first move, then every move from memory. Pebbles, start lines and the positions
  charms make are searched when the game meets them.
- **7 points: a search during play, not a table**
  ([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)). The solver keeps
  one entry for all 5,040 renumberings of the points, so the whole 7-point game is 77,608
  positions: about 0.3 s for the computer's first move, then every move from memory. With pebbles
  the computer uses win or loss only, which is fast.

### The difficulty dial

Each turn, the computer plays a best move with probability k. Otherwise it plays a random safe
line; it never closes its own triangle unless it has to. A best move keeps the best result perfect
play can reach: a win, else a draw, else any safe line. Against a careful beginner (never closes
a triangle on purpose, otherwise random), 4,000 games per cell:

| Best-move share k | Beginner wins moving first | Beginner wins moving second |
| --- | --- | --- |
| 0% | 51% | 51% |
| 25% | 40% | 39% |
| 50% | 27% | 29% |
| 75% | 13% | 21% |
| 90% | 5% | 14% |
| 100% | 0% | 11% |

- A perfect computer moving second never loses without charms. Never set k = 100% with the player
  moving first unless the player holds charms.
- Mistakes cluster early: a lower k for the first third of the game, the level's k after that.
- Bosses hold out ([decision 0005](decisions/0005-bosses-hold-out-when-losing.md)). On every
  world's boss (level 15) and every World 8 level, a best move in a losing position puts the loss
  off as long as possible, so the player has more turns to slip. This makes a boss harder than its
  k alone, most when it moves first: at k = 100% the beginner moving second wins about 2% instead
  of 11%. The table above is for every other level.
- The computer thinks for 400 to 1,200 ms on screen, even when the answer is instant.
- The core's strength steps map onto k. The core's difficulty bench plays Sim with three stand-in
  players: weak (k = 0), average (k = 0.5) and strong (k = 0.9), each never closing its own
  triangle on purpose.

### Why did I lose?

A Sim game is usually lost several moves before the triangle closes, so a loss can feel
unfair. After every loss, the result screen shows the turning point: the solver finds the first
move after which the player could no longer win, and the board replays it with that line marked.
The board shows safe-line counts for both sides, not only the player's.

## Charms

Charms are Sim's boosters. In Sim every line you own is a risk, so good charms help you shed or
dodge lines; charms that destroy or grab the opponent's lines backfire. The solver tested the
ideas on 508,251 lost positions in the middle of 6-point games, using the charm instead of a move:

| Idea | Lost positions turned into wins | Decision |
| --- | --- | --- |
| Erase an opponent's line | 0% | Dropped |
| Steal an opponent's line | 21%; as a free extra action it threw away a won game 89% of the time | Dropped |
| Snip: erase your own line | 99% | Kept |
| Gnome: move any line | 98% | Kept, with the no-triangle rule |
| Magpie: give your line away | 92% | Kept |
| Pebble: block a free path | 78%; as a free extra action, 1 use in 5 threw away a won game, but almost always some use was safe | Kept |
| Snooze: skip your turn | 39% | Kept |
| Twin Spin: the opponent draws two lines | 59%; as a free extra action it threw away a won game 5% of the time | Kept |

One good charm is worth almost a whole game, so charms stay scarce. They are never sold, as in
Pinfold.

**Against Pinfold's boosters.** Snip, Gnome and Magpie exist only because owning a line is bad in
Sim: they are Sixth Stone's own. Firefly does what Pinfold's Hint does, Pebble what its Wall does,
and Twin Spin echoes its Double dot. At launch only Firefly overlaps; it is shown as a creature
moment (fireflies swarming out of a jar), never as Pinfold's lightbulb.

### The seven charms

| Charm | Won from | Effect | Target | Limits |
| --- | --- | --- | --- | --- |
| Snip | World 1 boss | Erase one of your own lines; the path is free again | One of your lines | Can't target the opponent's lines or pebbles |
| Firefly | World 2 boss | Marks every line that still wins; if none does, the lines that put off the loss longest | None | Doesn't use your turn |
| Gnome | World 3 boss | Move any line to a free path; it keeps its owner | A line, then a free path | Can't move pebbles. Can't close a triangle for the line's owner |
| Magpie | World 4 boss | One of your lines becomes the opponent's | One of your lines | Can't close the opponent's triangle |
| Pebble | World 5 boss | Put a pebble on a free path | A free path | Pebbles can't be moved |
| Snooze | World 6 boss | Skip your turn | None | One per game |
| Twin Spin | World 7 boss | The opponent draws two lines on their next turn | None | If the first one closes their triangle, they lose at once. No charms during that turn |

Rules for every charm:

- Using a charm replaces your line for that turn. Firefly is the only exception.
- A charm can never close a triangle, for anyone. Targets that would do so are greyed out.
- The player brings 1 charm into a level in Worlds 1 to 4, and 2 from World 5 on.
- The computer announces every charm one full turn ahead, with a note and a mark on the target.
  If the player's answer makes the marked target illegal, the charm fizzles: it is spent, and the
  computer draws a line instead ([decision 0009](decisions/0009-a-broken-mark-fizzles.md)).
- A charm with nothing to target is greyed out and says why.
- Twin Spin needs at least two free lines, so the opponent can draw two.
- A pebble on the last free path ends the game in a draw.
- A line moved by a Gnome stays fogged if it was. A line erased by a Snip or given away by a
  Magpie is no longer fogged.
- How each charm was measured, and how often the player can answer each boss's announced trick
  with the charms they can bring, is in [`engine.md`](engine.md#measured-the-boss-tricks).

## Worlds

Worlds are chapters of one notebook, as in Pinfold (decision 0028 there): a world brings its
levels, its new idea, its boss, its map page and its music. It never changes the board's look.

Launch has 4 worlds of 15 levels, 60 levels in all. Worlds 5 to 8 come after launch, one every 1
to 2 months.

| World | Points | New idea | Computer k | Boss and trick | Charm won |
| --- | --- | --- | --- | --- | --- |
| 1 Mossy Meadow | 4 → 5 → 6 | The rule itself; danger warning on | 0–20% | Thistle, a hedgehog: erases one of its own lines each round. The player gets a Snip for each round, and at the mini-boss ([decision 0008](decisions/0008-thistle-fights-give-a-snip.md)) | Snip |
| 2 Foggy Fen | 6 | Hidden lines | 20–35% | Bog Wisp: hides 3 lines in fog, one more each round | Firefly |
| 3 Mushroom Hollow | 6 | Lines that move | 30–45% | The Gnome Gang: moves one of your lines every 4th turn, every 3rd in round 3 | Gnome |
| 4 Windy Willows | 6 | Lines that change owner | 40–55% | Magpie: hands you one of its own lines per round; two in round 3, 4 of its turns apart ([decision 0010](decisions/0010-magpie-hands-over-fewer-lines.md)) | Magpie |
| 5 Stony Brook (after launch) | 6 | Blocked paths; boards that start half drawn | 45–60% | Mossback, a troll: drops pebbles | Pebble |
| 6 Moonlit Glade (after launch) | 7 | Bigger board; the player starts more often | 55–70% | Sleepy Owl: skips its turn at the worst moment for you | Snooze |
| 7 Twin Oaks (after launch) | 6–7 | Double turns | 65–85% | Twin Squirrels: make you draw two lines | Twin Spin |
| 8 The Heartwood (after launch) | 5 → 6 → 7 | Everything; danger warning off | 80–100% | The Sixth Stone: plays perfectly, one round on each board size | — |

Inside a world, difficulty rises in waves: levels 1–3 teach the new idea, 4–7 practise it, 8 is
a mini-boss (one round, the trick at its weakest), 9–13 mix it with older ideas, 14 is a
breather, and 15 is the boss (best of 3 rounds, the trick stronger each round). Losing a boss
fight offers a retry with one free Firefly. Level files follow the core's level format; Sim's
fields are in [Level fields](#level-fields).

A 5-point board can end in a draw, so World 1's 5-point levels count a draw as a pass only where
the level says so (the tutorial's lesson 3 celebrates it).

### Pebbles and draws

A pebble takes a line out of play, so a 6- or 7-point board with pebbles can fill up with no
one-colour triangle. Such a draw counts like any other ([A turn](#a-turn)). Levels keep these
draws rare by where they put pebbles.

On 6 points, from the solver and 20,000 games per layout between two careful random players:

| Pebbles at the start | Perfect play | Draws in random play |
| --- | --- | --- |
| None | Second player wins | 0% |
| 1 | Second player wins | 2% |
| 2 sharing a point | Second player wins | 4% |
| 2 not touching | Second player wins | 16% |
| 3 at one point | Draw | 9% |
| 3 in a path | Draw | 26% |
| 3 in a triangle | Draw | 23% |
| 3 not touching | Draw | 61% |

On 7 points, a draw is possible only when no single point touches every pebble. Pebbles that all
meet at one point leave six points with every line between them free, and six such points always
hold a one-colour triangle.

- A 6-point level uses one or two pebbles. Two pebbles share a point unless the level wants
  draws.
- Three or more pebbles only in a level built for a draw: perfect play then draws.
- A 7-point level that must not draw puts all its pebbles around one point.
- A 7-point level where the computer holds out has no pebbles. Holding out needs the full search,
  which takes seconds with pebbles on 7 points
  ([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)).
- The Pebble charm needs no rule of its own. When it can't save a lost game, it sometimes turns
  it into a draw.
- The Pebble charm can be used against a computer that holds out on 7 points. The computer then
  holds out within a time limit, and plays win or loss only for a move when the search runs out of
  time ([decision 0011](decisions/0011-holding-out-after-a-pebble-on-7-points.md)).
- The level checker (G-06) reports each level's draw rate, so a layout that draws too often is
  caught before release.

### Stars

Stars use the core's rules. Sim's default: 1 star for a win, 2 for a win without a charm, 3 for a
win with the danger warning off. G-06 checks that every level can earn 3 stars.

## The daily puzzle

One "win in 2" puzzle a day, the same for everyone. The side to move has exactly one winning line,
at least 3 safe lines, and wins within 2 of its own moves whatever the opponent does.

The 6-point board gives only **167** different puzzles of this kind once the points are relabelled
(counted during the review). A relabelled copy looks different on screen but plays the same, and
regular players would start to recognise them in about 5 months. So:

- Puzzles come from a list made in the CLI and shipped with the app, not searched on the phone.
- The list mixes 5-, 6- and 7-point puzzles, plus puzzles with pebbles and with a charm in hand.
  Holding a charm back often wins too, only later, so a charm puzzle has exactly one action that
  wins in 2, and that action is the charm ([`engine.md`](engine.md#the-daily-puzzles)).
- The core's day clock decides what "today" is, so the puzzle changes at the same moment as
  Pinfold's.
- The puzzle for a date never changes after release. A test pins the first 30 days.

## The first five minutes

Players learn by playing, in four lessons of about 30 seconds, with no rule screens. The core's
tutorial runs them as guided steps.

1. **Draw a line.** Four points, no opponent. Drag from one point to another.
2. **Don't close your own triangle.** Four points, two of the player's Ember lines already drawn.
   Touching the third line turns it into a danger line, and a note explains in one sentence.
3. **Five points: survive.** A game against the beginner computer on five points. Careful play
   ends in a draw, and the draw is celebrated.
4. **The sixth stone.** A sixth point appears. The note: "Now someone always closes a triangle."
   The first real game.
5. **The first Snip.** Around level 3, the first time the player has no safe line, the game
   pauses, a free Snip appears and the note points at it.

Done when (for the tutorial task): a new player reaches their first real game within 3 minutes
without help.

## Look

Sixth Stone launches with its own look, not Pinfold's Notebook theme: **Moss and Ember**
([decision 0003](decisions/0003-look-moss-and-ember.md)). Warm kraft paper, the player's ember
orange against the computer's deep moss green, their pale inks for hatching and shading, Fraunces
for headings and Figtree for everything else. Every hex code, and the checks behind them, are in
the decision and on [`design/looks.md`](design/looks.md). D-01 puts the look on the canvas. More
board themes can come after launch as Shop cosmetics; which ones is decided then. Each is Sixth
Stone's own idea, never another game's cosmetic (Pinfold's decision 0053, in
[`design/worlds.md`](design/worlds.md#board-themes)).

The prompts in [`design/illustrations.md`](design/illustrations.md) name the look's four inks, so
the pictures are generated and checked in their final colours.

- **The player draws in Ember, the computer in Moss.** Two players on one phone use the same two
  inks.
- **The board frame:** the round board in the middle, the boss or the gnome facing the player
  across it, like a duel.
- **Points** are small standing stones, upright and leaning a little, each with its own rune mark
  carved in. All of it is drawn in code ([`design/stones.md`](design/stones.md); a later piece style
  can change them).
- **Lines** are spun out like thread from point to point, with a slight sag that settles. Not
  faded in.
- **A danger line** is dashed in the player's ink and pulses three beats, then stops (core motion
  rule: nothing moves for more than 5 seconds).
- **A closed triangle** cracks, then is scribbled over in its owner's ink and its area hatched,
  like a crossed-out sum.
- **A fogged line** is a thin grey pencil line, drawn twice, so its shape tells it from the inks.
- **A pebble** is a small, flat, hatched pebble with a tuft of moss, sitting in the middle of a
  dotted path ([`design/stones.md`](design/stones.md)).
- **The parts around the board are rune stones** drawn in ink: buttons are stone slabs that sink
  onto a hatched foot when pressed, cards are slabs, stars are standing stones
  ([decision 0012](decisions/0012-parts-drawn-as-rune-stones.md)).
- **Sizes and drawing rules** for the board, its pieces and the frame around it are on
  [`design/board.md`](design/board.md), drawn on the canvas.
- **How it all moves,** with each sound's start to the millisecond, is on
  [`design/motion.md`](design/motion.md).
- **Characters live around the board, never on it:** the boss or the gnome across the board, the
  doodles on the map page.

A painted "Gnome Grove" theme is a possible later cosmetic, not a launch item.

## Pictures

All pictures follow the core's illustration rules and pipeline: pen on paper, four inks only,
transparent background, no letters. ChatGPT image generation makes the sheets. The core's picture
script cuts them, sets the inks, makes the dark and theme versions, and writes the asset register
rows. Prompts never name artists, studios, games or brands.

Launch needs 15 sheets: the gnome's moods and strengths, the 7 charms, and for each of the 4 launch
worlds a boss sheet and two map sheets. Mini-bosses reuse their world's boss, and the rune marks
are drawn in code. The full list and the reasons are in [`design/worlds.md`](design/worlds.md); the
prompts and file names are in [`design/illustrations.md`](design/illustrations.md).

## Sounds and music

Sim follows the core's sound rules: the game works on mute, few sounds in a level, sound starts
with its vibration, notes made in code use only D, E, G and A.

Launch needs 6 music tracks from Suno (map, one per launch world, boss), one optional tense boss
track, and 4 source sounds from Suno Sounds or a phone: a pen line, a scribble, a scissors snip
and a wing flap. Three charm sounds and the sixth stone's waking are made in code; danger, low
safe lines, the boss's announcement and every result sound come from the core. Prompts, settings
and file names are in [`design/sound.md`](design/sound.md).

No adaptive music layers at launch. The boss track can crossfade to its tense version when the
player has 2 safe lines or fewer, using the core's music fades.

## Audience, money and store

- **Audience:** casual adults and teens, as for Pinfold, not "Designed for Families"
  ([decision 0002](decisions/0002-audience-teens-and-adults.md)). The store page must read as a
  strategy game for grown-ups, because the gnome and the forest could make it look like a
  children's game.
- **Money:** the core's model: cosmetics for sale and to earn, optional rewarded ads, nothing for
  sale that helps you win, charms never sold.
- **Store:** the core's pipeline: privacy policy, Data safety, screenshots drawn from the app's
  own screenshots. A personal Play account must run a closed test with 12 testers for 14 days. It
  may apply to every new app, not only the first: a release task checks this early, before the
  launch date is planned.
- **Brand:** Sixth Stone is released under the series' studio brand, decided for the whole series
  in the series repository.

## How we work

Pinfold's working rules hold from the first task: one issue per session and per pull request, CI
green before merge, the asset register, decision records, the engine free of Android code, status
only in GitHub Issues. F-01 copies Pinfold's `CLAUDE.md` into this repository, cut down to what an
engine-only project needs. In the series repository the series' `CLAUDE.md` takes over. Task IDs
use Pinfold's letters (F foundation, P POC, B brand, D design, G game, A app, V visuals and sound,
C money, Q quality, R release, X open decisions).

## Gates

- **POC "go" (P-03).** Given without a test with people
  ([decision 0004](decisions/0004-poc-go-without-a-human-test.md)). Simulated players tune the
  engine and every level: the solver proves each level can be won, and the difficulty bench
  plays it with its weak, average and strong stand-ins.
- **Design gate (D-04).** The owner approves the board and a map page on the canvas, the motion
  page, and the face prompts in [`design/illustrations.md`](design/illustrations.md). Visual work
  waits for it. The faces themselves are pictures, so they are judged in V-01, as each sheet is
  kept.

Four questions about people stay open. The closed test before launch measures them, with the
log, survey and pass marks in the [POC charter](poc/README.md).

1. Do people come back for another game?
2. After a loss, can they say why they lost?
3. Is the 6-point board deep enough, or do players want 7 points sooner?
4. Does the danger warning help or spoil the game?

## The tasks

<a id="first-tasks"></a>

Every task is an issue. The order to run them is the tracker page, "Sixth Stone tracker", and
`CLAUDE.md`, "The line", says how a new task gets its place. The red line on the page is the move
into the series repository.

**Before the move, in this repository** (no core needed): the engine and its measurements; F-02,
which checks [What the core gives and what Sim adds](#what-the-core-gives-and-what-sim-adds)
against G-30's write-up; the design on the canvas (D-01 board and pieces, D-03 motion, D-07 a
map page, then the design gate D-04); the music and source sounds (V-02); and the picture sheets
(V-01) once D-04 has passed.

**The move and after, in the series repository.** These are Pinfold's cards:

| Card | What it does for Sixth Stone |
| --- | --- |
| [F-23](https://github.com/Pavelya/dots/issues/557) | Moves the engine, CLI, docs and decisions into `games/sixthstone/`, with their history |
| [F-24](https://github.com/Pavelya/dots/issues/558) | Carries this repository's open cards over, named as Pinfold's X-27 decides |
| [A-58](https://github.com/Pavelya/dots/issues/559) | Points joined by lines, and a move picked from point to point, in the core |
| [R-19](https://github.com/Pavelya/dots/issues/560) | Archives this repository |
| [R-20](https://github.com/Pavelya/dots/issues/561) | Sixth Stone's accounts and keys |
| [A-59](https://github.com/Pavelya/dots/issues/562) | Sixth Stone's first app build on the core, after its board view (A-01) |
| [R-21](https://github.com/Pavelya/dots/issues/563) | The privacy policy and terms cover Sixth Stone |
| [R-22](https://github.com/Pavelya/dots/issues/564) | Sixth Stone's closed test and launch |

Sixth Stone's own cards that need the core (G-19, A-01, then the worlds) move over with F-24 and
run after A-58.

## Level fields

A Sim level adds these fields to the core's level format. Field names may change; every field
must exist in some form.

| Field | Meaning |
| --- | --- |
| `points` | 4, 5, 6 or 7 |
| `firstPlayer` | `player`, `computer` or `alternate` (by round) |
| `start` | Lines already drawn when the level begins: the player's, the computer's, the pebbles', as point pairs |
| `fogged` | Computer lines whose owner the player can't see |
| `computer.bestMoveShare`, `computer.earlyBestMoveShare` | The k dial, for the whole game and its first third |
| `computer.holdsOut` | On for bosses and World 8: when losing, the computer puts the loss off as long as it can (decision 0005). Never with start pebbles on 7 points (decision 0006). After a Pebble charm on 7 points, it holds out within a time limit set by the app (decision 0011) |
| `computer.charms` | Charms the computer may use, and when its boss script allows |
| `player.charmSlots`, `player.giftedCharms` | How many charms the player brings, and any the level hands over |
| `dangerWarning` | On, off, or the player's setting |
| `drawCountsAsPass` | Only for levels that can end in a draw: 4 and 5 points, or any board with pebbles |
| `targets.weakPass` | The share of games the weak stand-in must pass, which the bench checks in CI |

## Open decisions

Build with the default until each is settled.

| ID | Decision | Default |
| --- | --- | --- |
| X-01 | Name | Settled: Sixth Stone ([decision 0001](decisions/0001-name-sixth-stone.md)) |
| X-02 | Audience | Settled: casual adults and teens ([decision 0002](decisions/0002-audience-teens-and-adults.md)) |
| X-03 | 7 points earlier than World 6? | No. The bench's numbers on 6 and 7 points inform it; the closed test settles it |
| X-04 | Turn timer (the design doc's World 7) | Dropped. If it comes back, Settings can switch it off |
| X-05 | A second language | English only, all text in resources |
| X-06 | Sixth Stone's look: paper, inks, fonts, board frame | Settled: Moss and Ember ([decision 0003](decisions/0003-look-moss-and-ember.md)) |

Decisions for the whole series (the studio brand, separate apps, what is shared and what each game
owns) are recorded in the series repository, not here.

## Appendix: the reference solver

The solver behind every measured number on this page. Port it to Kotlin in G-02 and keep its
results as tests.

```python
import itertools, sys
from functools import lru_cache

def build(n):
    edges = list(itertools.combinations(range(n), 2))
    idx = {e: i for i, e in enumerate(edges)}
    tri = []  # for each edge: pairs of edges that close a triangle with it
    for (a, b) in edges:
        tri.append([(idx[tuple(sorted((a, c)))], idx[tuple(sorted((b, c)))])
                    for c in range(n) if c not in (a, b)])
    return edges, tri

def solve(n):
    edges, tri = build(n)
    E = len(edges)
    sys.setrecursionlimit(10000)

    @lru_cache(maxsize=None)
    def win(state, p):
        """True = side p (1 or 2) to move wins, False = loses, None = draw.
        state is base-3: digit i = owner of edge i (0 empty)."""
        owners, s = [], state
        for _ in range(E):
            owners.append(s % 3); s //= 3
        empties = [i for i in range(E) if owners[i] == 0]
        if not empties:
            return None  # only possible on 4 or 5 points
        safe = [i for i in empties
                if not any(owners[a] == p and owners[b] == p for a, b in tri[i])]
        if not safe:
            return False  # every move closes a triangle
        any_draw = False
        for i in safe:
            r = win(state + p * 3 ** i, 3 - p)
            if r is False:
                return True
            if r is None:
                any_draw = True
        return None if any_draw else False

    return win(0, 1)

# solve(5) -> None (draw); solve(6) -> False (the first player loses)
```

**How the charm numbers were measured.** Take every position reachable when neither player
closes a triangle on purpose. Keep positions in the middle of the game (each side has at least 2
lines) where the side to move loses with perfect play. For each charm, try every legal use
instead of a move, and count the positions where at least one use turns the result into a win.
Repeat with the charm as a free extra action, to see how often it throws away a won position.

**How the dial was measured.** 4,000 games per setting between a careful beginner (never closes a
triangle if a safe line exists, otherwise random) and a computer that plays a solver-best move
with probability k and a random safe line otherwise.

**How the daily puzzles were counted.** Every reachable 6-point position where each side has at
least 2 lines, the side to move has at least 3 safe lines and exactly one winning line, and it
wins within 2 of its own moves whatever the reply. 114,840 positions pass. Folded over the 720
relabellings of the points, they are 167 different puzzles.
