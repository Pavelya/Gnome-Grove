# The engine

The `engine` module holds Sixth Stone's rules, solver and computer opponent as plain Kotlin, package
`sixthstone.engine`. This page explains the solver and the computer. The rules
are in [`start-here.md`](start-here.md#rules).

## Positions as bit masks

A board of n points has n(n−1)/2 lines, numbered (0,1), (0,2) … (n−2,n−1). A set of lines is a bit
mask: bit i is line i. A position is three masks: the lines of the side to move (`mine`), the lines
of the other side (`theirs`) and the pebbles. 21 lines fit in an `Int`, so a whole position fits in
one `Long`.

## Values

The solver gives every position a `Value`, for the side to move:

- **Outcome:** win, loss or draw with perfect play.
- **Lines to the end:** how many more lines are drawn before the game ends, counting the last one.
  The winner ends the game as soon as it can; the loser puts it off as long as it can. So a computer
  that follows the values wins fast and loses slowly. A draw ends only when every free line is
  drawn, so its count is the number of free lines.

Examples: a side with no safe line left has "loss in 1" (it must draw a line that closes its own
triangle). The empty 6-point board is "loss in 15" for the first player: it loses, but perfect
play holds out until the last line.

## The solver

`Solver(board)` searches every position perfect play could pass through and remembers each value,
so a position met twice is solved once. Its main calls:

| Call | What it answers |
| --- | --- |
| `value(state)` | The value of a game position for the side to move |
| `value(mine, theirs, pebbles)` | The same, for masks |
| `lineValues(state)` | The value of drawing each free line |
| `bestLines(state)` | The lines perfect play would draw: every line with the best value |

The solver sees through fog and ignores charms (`CharmSolver` searches with them: [Charms](#charms)).
It works on any board, with any pebbles, and with
start lines that no game would reach by turns (for example three lines for one side and none for
the other).

`OutcomeSearch(board)` is the reference solver from start-here, as written: it knows only win, loss
or draw, tries lines in index order, and stops at the first line that wins. It searches far fewer
positions. Its counts are the ones start-here quotes as "positions searched".

### Folding the renumberings

`FoldedSolver(board)` answers the same calls as `Solver`, and `outcome` as `OutcomeSearch` does,
but keeps one entry for a position and every renumbering of its points. That is what makes 7
points possible: a 7-point position has 5,040 renumberings
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)).

To find a position's entry, it gives each point a fingerprint that renumbering can't change: how
many lines of each side and pebbles meet there, and the same for its neighbours. It puts the
points in order of fingerprint and tries every order of the points whose fingerprints are equal.
The smallest key wins. This tries a handful of orders instead of all 5,040. Tests check that every
renumbering gives the same key, and that every 6-point position folds into 6,617 entries, the
count that trying all 720 renumberings of each gives.

**With pebbles.** Pebbles never move during a search, so only the renumberings that leave every
pebble where it is can turn one of its positions into another. There are few of them: 12 for
pebbles on 0-1 1-2 2-3 of 7 points, 48 for most layouts, 240 at most. When there are 48 or fewer,
the solver tries each of them through lookup tables instead of using fingerprints. On the 7-point
layouts below that have 48 or fewer, it is two to four times faster. It joins exactly the same positions, so every count
stays the same. With more than 48, the pebbles leave many symmetries, which the fingerprints find
faster. Tests check that both ways join the same positions.

**Line order.** The folded solver's win-or-loss-only search (`outcome`, `lineOutcomes`) stops at
the first line that wins, so the sooner it tries a winning line, the less it searches. It tries the
side to move's safe lines in this order, not in index order:

1. Lines the other side could draw too come first. A line that would close the other side's
   triangle is one only the side to move can draw, so it keeps for later.
2. Within each group, the fewer of the mover's own free lines a line makes unsafe, the sooner it
   is tried. Sim is lost by running out of safe lines.
3. Equal lines go in index order.

The answers are the same as in index order; only the positions searched change. In index order,
the same position with its points renumbered could take four times as long. On the slowest
positions the computer meets with pebbles on 7 points, ordering searches well under half as many
positions (G-22). A test checks both on three of them. The full search values every line, so its
order changes nothing.

### Measured

From `cli solve 4` to `cli solve 7` on an Apple M1 with JDK 21. Tests pin every count.

| Board | Result | Reference search | Full search, with lines to the end | Both, folded (win or loss only in the line order above) |
| --- | --- | --- | --- | --- |
| 4 points | Draw (in 6 lines) | 247 positions, under 0.01 s | 247 positions, under 0.01 s | 18 and 18 positions |
| 5 points | Draw (in 10 lines) | 10,758 positions, 0.01 s | 11,793 positions, 0.01 s | 113 and 136 positions |
| 6 points | Second player wins (loss in 15 for the first) | 112,096 positions, 0.04 s | 1,350,022 positions, 1.1 s | 418 and 2,250 positions, 0.02 s |
| 7 points | Second player wins (loss in 19 for the first) | 10,355,867 positions, 2.5 s | Runs out of memory: 359,421,531 positions | 9,664 positions, 0.01 s; 77,608 positions, 0.24 to 0.37 s |

The full 6-point search meets exactly the 1,350,022 positions both sides can reach without closing
their own triangle. On 7 points that number is 359,421,531, found by unfolding the folded search.

With pebbles on 7 points (`cli solve 7 --pebbles 0-1,0-2`), folding saves less, because pebbles
break the symmetry. These 8 layouts of 1 to 4 pebbles take the shapes start-here's
[Pebbles and draws](start-here.md#pebbles-and-draws) tries on 6 points, and 4 around one point.
Every one is a second-player win. Times are for the first search in a new process.

| Pebbles | Win or loss only, folded | Full, folded |
| --- | --- | --- |
| 0-1 | 47,467 positions, 0.06 s | 688,562 positions, 2.0 s |
| 0-1 0-2 | 73,894 positions, 0.06 s | 1,434,215 positions, 3.5 s |
| 0-1 2-3 | 23,845 positions, 0.02 s | 1,499,339 positions, 3.7 s |
| 0-1 0-2 0-3 | 40,196 positions, 0.04 s | 774,634 positions, 1.4 s |
| 0-1 1-2 2-3 | 84,329 positions, 0.04 s | 2,381,059 positions, 2.3 s |
| 0-1 1-2 0-2 | 10,520 positions, 0.02 s | 210,029 positions, 0.7 s |
| 0-1 2-3 4-5 | 91,521 positions, 0.09 s | 665,341 positions, 1.6 s |
| 0-1 0-2 0-3 0-4 | 10,103 positions, 0.01 s | 227,930 positions, 0.5 s |

From the empty board the line order doesn't always help: it searches more on three of these
layouts and less on the other five, and the slowest, 0-1 2-3 4-5, takes half as long. During play
it helps far more (below).

### 6 points: search, not a table

The computer searches 6 points during play with one folded solver
([decision 0007](decisions/0007-six-point-table.md)). Its first move solves the whole game, 2,250
positions, and every later move reads memory. Positions no game reaches by turns, such as a
level's start lines or what a charm makes, are searched when the game meets them. Every 6-point
position without pebbles folds into 6,617 entries; valuing them all takes about 50 ms. Tests check
that one folded solver agrees with the plain solver on 10,000 positions from random games and
2,000 uneven ones.

From `cli table 6` on an Apple M1 with JDK 21, three runs, with a new folded solver for each of 200
games against a careful beginner:

| | Time |
| --- | --- |
| The computer's first move, first in a new process | 19 to 20 ms, with the JIT's warm-up |
| The computer's first move | 4.5 to 5.0 ms on average, 54 ms at most |
| Every later move | 5 to 6 µs on average, under 0.1 ms at most |
| Positions kept after a game | 2,248 on average, 2,249 at most |
| Valuing every position | 48 to 61 ms |

**With pebbles.** The computer uses the same folded solver, so one solver holds every 6-point
position it meets, with or without pebbles, and holding out works with pebbles as without them.
The plain solver gives the same values but is 2 to 7 times slower and keeps 4 to 45 times more
positions. Its memory reaches 9.4 MB on 0-1; the folded solver's stays under 0.6 MB on every
layout below (9 bytes a place, at most two thirds of the places full). Tests check that the
folded solver values every line as the plain one does on positions from each of these layouts,
and that the computer draws the same lines for the same seed.

From `cli table 6`, three runs: the computer's first move on the empty board, each search new.

| Pebbles | Result | Folded search (the computer's) | Plain search, to compare |
| --- | --- | --- | --- |
| 0-1 | Second player wins | 12,771 positions, 14 to 15 ms | 570,839 positions, 105 to 107 ms |
| 0-1 0-2 | Second player wins | 20,162 positions, 9 ms | 230,018 positions, 36 to 37 ms |
| 0-1 2-3 | Second player wins | 15,869 positions, 8 ms | 241,340 positions, 39 to 40 ms |
| 0-1 0-2 0-3 | Draw | 7,989 positions, 3 to 4 ms | 88,443 positions, 13 ms |
| 0-1 1-2 2-3 | Draw | 23,535 positions, 6 to 7 ms | 92,897 positions, 14 ms |
| 0-1 1-2 0-2 | Draw | 2,964 positions, 3 ms | 92,449 positions, 14 ms |
| 0-1 2-3 4-5 | Draw | 2,299 positions, 2 ms | 102,357 positions, 16 ms |

### 7 points: search, not a table

A table of every 7-point position without pebbles would hold 243,895 entries, a 1.7 MB file with
6-byte keys, and take about 3 s to build. The computer searches instead
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)). From `cli table 7`,
with a new solver for each of 200 games against a careful beginner:

| | Time |
| --- | --- |
| The computer's first move | 0.29 s on average, 0.33 s at most; 0.36 s first in a new process |
| Every later move | Under 0.2 ms |
| A lookup, once every position is valued | 8 µs |

## Charms

The rules of the seven charms are in [`start-here.md`](start-here.md#charms). In the engine:

| Charm | Action | Targets |
| --- | --- | --- |
| Snip | `Action.Snip(line)` | One of your own lines |
| Firefly | `Action.Firefly` | None. Doesn't end the turn |
| Gnome | `Action.Gnome(from, to)` | Any drawn line, then a free path that doesn't close a triangle for its owner |
| Magpie | `Action.Magpie(line)` | One of your own lines that doesn't close a triangle for the opponent |
| Pebble | `Action.Pebble(line)` | A free path |
| Snooze | `Action.Snooze` | None. Once per game for each side |
| Twin Spin | `Action.TwinSpin` | None. Needs two free lines |

- `state.charmUses(charm)` lists every legal use of a charm by the side to move.
- `state.unusable(charm)` says why there is none, as a code (`Unusable`), or null when there is
  one. The app greys the charm out and says why in its own words.
- `state.twinSpinLines` is 2, then 1, while a Twin Spin makes the side to move draw two lines.
  No charm can be used until that turn ends.
- A game record writes a charm as its word with its target: `snip:0-3`, `gnome:0-3>1-2`,
  `snooze`.

### Searching with charms

`CharmSolver(board)` values a position with the charms both sides hold. Each turn it tries every
line and every legal use of every charm in hand, by the same rules as the game. It answers:

| Call | What it answers |
| --- | --- |
| `value(state)` | The value for the side to move, charms included |
| `actionValue(state, action)` | The value of one action: a line or a charm use |
| `actionValues(state)` | Every legal action and its value |
| `bestActions(state)` | The actions perfect play would take |
| `fireflyLines(state)` | The lines a Firefly marks: every line that still wins; if none, every line that draws; if none, the lines that put the loss off longest |
| `outcome(state)` | Win, loss or draw only, for the side to move, charms included |
| `actionOutcome(state, action)` | The same, after one action |

- Lines to the end count lines drawn; a charm draws none.
- A Firefly changes nothing on the board, so the search leaves it out. A second Snooze in one hand
  is worth nothing, since each side can Snooze once.
- Positions where no charm is left come from the folded solver, and positions with charms are
  folded the same way.
- `outcome` stops at the first action that wins, and takes positions with no charm left from the
  folded solver's win-or-loss search, so it searches far fewer positions than `value`. It reads
  any position `value` has already valued. The charm table and the boss tricks below need only
  win, loss or draw, so they use it: on 7 points it measures a hand in about a second, where
  `value` takes over 15 minutes. Tests check that it gives `value`'s outcome on 4 to 7 points.

From a test run on an Apple M1 with JDK 21: the first player on the empty 6-point board, holding
the charms named, against an opponent with none unless named. Each search new.

| First player's charms | Opponent's | Value for the first player | Positions with charms | Time |
| --- | --- | --- | --- | --- |
| Snip | | Win in 15 | 2,250 | 30 ms |
| Gnome | | Win in 13 | 2,250 | 96 ms |
| Magpie | | Win in 13 | 2,250 | 42 ms |
| Pebble | | Win in 13 | 2,250 | 334 ms |
| Snooze | | Win in 15 | 2,250 | 11 ms |
| Twin Spin | | Win in 14 | 4,499 | 13 ms |
| Snip, Gnome | | Win in 12 | 6,353 | 52 ms |
| Snip | Snip | Loss in 17 | 5,368 | 23 ms |
| Snip, Pebble | | Win in 12 | 195,670 | 0.5 s |
| Pebble | Pebble | Loss in 13 | 335,679 | 1.8 s |
| Gnome, Magpie | Gnome | Win in 13 | 12,434 | 147 ms |

Pebbles cost the most: every pebble layout is a new set of positions to search.

### Measured: the charm table

From `cli charms`, as start-here's appendix describes: every position both sides reach on 6
points without closing their own triangle, where each side has at least 2 lines and the side to
move loses with perfect play. The side to move holds one charm and tries every legal use of it
instead of a line. A position counts if one use leaves the opponent lost. Positions are counted
before folding: the folded solver's `reachablePositions()` gives each folded position with how
many it stands for. A test fails if a charm is more than 1 point off start-here's table.

The appendix's second measurement uses the charm as a **free extra action**: in the 840,180
positions where the side to move wins (each side with at least 2 lines), it uses the charm and
then still takes its turn. A use throws the win away if the side to move no longer wins after it.
"Uses" is the share of all legal uses that throw the win away; "every use" is the share of
positions where no use is safe. A Twin Spin used this way makes the opponent draw two lines after
the mover's own line.

| Charm | Lost positions turned into wins | start-here | Free: uses that throw the win away | Free: every use does |
| --- | --- | --- | --- | --- |
| Snip | 504,471 of 508,251: 99.3% | 99% | 4.1% | 0% |
| Gnome | 499,521: 98.3% | 98% | 22.5% | 0% |
| Magpie | 465,237: 91.5% | 92% | 0% | 0% |
| Pebble | 394,449: 77.6% | 78% | 20.0% | 0.15% |
| Snooze | 198,831: 39.1% | 39% | 0% | 0% |
| Twin Spin | 297,981: 58.6% | 59% | 5.4% | 5.4% |

Pebble and Twin Spin sit between Magpie and Snooze. Like Gnome, a Pebble put in the wrong place
can cost a won game, but almost always some place is safe. The Twin Spin has one use, so its two
columns are the same. The whole measurement takes under 1 s.

**On 7 points**, where World 6 is played and World 7 in part, from `cli charms 7`: the same
measurements on every 7-point position both sides reach, each side with at least 2 lines. Without
pebbles no 7-point position draws, so each is lost or won: 143,997,332 lost and 215,419,767 won.
The 6-point shares from the table above in brackets.

| Charm | Lost positions turned into wins | Free: uses that throw the win away | Free: every use does |
| --- | --- | --- | --- |
| Snip | 137,729,102 of 143,997,332: 95.6% (99.3%) | 1.3% (4.1%) | 0% (0%) |
| Gnome | 142,686,992: 99.1% (98.3%) | 18.1% (22.5%) | 0% (0%) |
| Magpie | 138,318,194: 96.1% (91.5%) | 0% (0%) | 0% (0%) |
| Pebble | 97,668,137: 67.8% (77.6%) | 11.7% (20.0%) | 252 positions, under 0.001% (0.15%) |
| Snooze | 48,689,312: 33.8% (39.1%) | 0% (0%) | 0% (0%) |
| Twin Spin | 62,451,578: 43.4% (58.6%) | 3.2% (5.4%) | 3.2% (5.4%) |

- **The order hardly changes.** Gnome, Magpie and Snip still turn 95% or more of lost positions
  into wins; Gnome is first and Snip third. Pebble, Twin Spin and Snooze save 5 to 15 points fewer
  than on 6 points, and keep their order.
- **A free use throws a win away less often** on 7 points, for every charm that can.

Both measurements take about 18 s on an Apple M1 with JDK 21. A test pins every charm's count of
lost positions turned into wins.

### Measured: the boss tricks

From `cli tricks`. Each boss's trick is the charm it uses: Thistle a Snip of its own line, the
Gnome Gang a Gnome that moves one of the player's lines, Magpie a Magpie, Mossback a Pebble, the
Sleepy Owl a Snooze, the Twin Squirrels a Twin Spin. Bog Wisp's fog changes no line, and fog
levels are proved with the fog lifted, so the solver can't tell it from no trick. The Sixth Stone
has no trick.

**How.** The positions are the charm table's, with each side holding at least 2 lines. The player
is to move and holds a hand they can bring to that boss (below). The boss has just drawn its line
and announced its trick, with a mark on the target worst for the player. Only positions the player
wins are kept: with that hand, against a boss holding nothing. The player takes one action, a line
or a charm, knowing the mark. On its next turn the boss uses the trick instead of a line, and from
there both sides play perfectly with what is left. The trick has **no answer** in a position if
every action leaves the player not winning.

start-here doesn't say what happens when the player's answer makes the marked target illegal, for
example by drawing on the path a Gnome was to move to. So there are two readings:

- **Fizzles:** the trick is lost and the boss draws a line instead.
- **Picks again:** the boss uses the trick on another legal target, the one worst for the player.

**Hands.** One charm from each boss already beaten, Firefly left out (it changes no value): 1 in
Worlds 1 to 4, 2 from World 5. In World 1 the player owns no charm; a Snip is measured there to
show what a Snip handed over for the fight would do. Each trick is measured once per
announcement. On 6 points every trick is measured; on 7 points, the Sleepy Owl's and the Twin
Squirrels' ([below](#on-7-points)).

The share of won positions where the trick has no answer. With two charms, every pair of owned
charms was measured; the table gives the best and the worst pair.

| World | Boss | Player's hand | Won positions | No answer: fizzles | No answer: picks again |
| --- | --- | --- | --- | --- | --- |
| 1 | Thistle | None | 840,180 | 97.5% | 97.5% |
| 1 | Thistle | Snip | 1,345,371 | 12.0% | 12.0% |
| 3 | Gnome Gang | None | 840,180 | 65.1% | 88.6% |
| 3 | Gnome Gang | Snip | 1,345,371 | 1.0% | 12.9% |
| 4 | Magpie | None | 840,180 | 59.8% | 79.5% |
| 4 | Magpie | Snip | 1,345,371 | 14.1% | 28.5% |
| 4 | Magpie | Gnome | 1,344,021 | 1.6% | 25.9% |
| 5 | Mossback | None | 840,180 | 60.7% | 71.2% |
| 5 | Mossback | One of Snip, Gnome, Magpie | 1,316,037 to 1,345,371 | 0.8% to 4.1% | 3.0% to 4.0% |
| 5 | Mossback | Best pair: Snip and Snip, or Snip and Gnome | 1,348,431 | 0% | 0% |
| 5 | Mossback | Worst pair: Magpie and Magpie | 1,341,237 | 1.0% | 0.7% |
| 6 | Sleepy Owl | None | 840,180 | 42.9% | 42.9% |
| 6 | Sleepy Owl | One of Snip, Gnome, Magpie, Pebble | 1,316,037 to 1,345,371 | 0.4% to 6.5% | the same |
| 6 | Sleepy Owl | Best pairs: any with Snip or Gnome | 1,348,251 to 1,348,431 | 0% | 0% |
| 6 | Sleepy Owl | Worst pair: Pebble and Pebble | 1,333,149 | 0.8% | 0.8% |
| 7 | Twin Squirrels | None | 840,180 | 66.8% | 66.8% |
| 7 | Twin Squirrels | One of Snip, Gnome, Magpie, Pebble, Snooze | 1,178,811 to 1,345,371 | 2.2% to 41.5% | the same |
| 7 | Twin Squirrels | Best pair: Snip and Pebble | 1,348,431 | 0.4% | 0.4% |
| 7 | Twin Squirrels | Worst pair: Pebble and Pebble | 1,333,149 | 17.4% | 17.4% |

- **With no charm, every trick wins most positions.** A charm is worth almost a whole game, and a
  trick is a charm. In World 1 the player owns none, so Thistle's Snip has no answer in 97.5% of
  the player's won positions.
- **Breaking the mark is the main answer** to the Gnome Gang and Magpie: drawing on the path the
  Gnome was to move to, or making the line the Magpie was to hand over close the player's own
  triangle. Where the trick fizzles, one charm leaves 1.0% and 1.6% with no answer; where the boss
  picks again, 12.9% and 25.9%.
- **From World 5, two charms answer almost everything.** The Sleepy Owl's Snooze and the Twin
  Squirrels' Twin Spin have no target, so the two readings agree. A Snooze alone is a poor answer
  to a Twin Spin (41.5%), and so is a Pebble alone (25.2%).

#### On 7 points

World 6 is played on 7 points, and World 7 on 6 and 7. From `cli tricks 7`: the same
measurement on the 7-point positions of [the charm table](#measured-the-charm-table), for the
Sleepy Owl and the Twin Squirrels, with the hands the player can bring there. Neither trick has a
target, so the two readings agree and the table gives one column. The 6-point share for the same
hands in brackets, from `cli tricks`.

| World | Boss | Player's hand | Won positions | No answer |
| --- | --- | --- | --- | --- |
| 6 | Sleepy Owl | None | 215,419,767 | 30.6% (42.9%) |
| 6 | Sleepy Owl | One of Snip, Gnome, Magpie, Pebble | 348,395,414 to 358,917,989 | 0.4% to 4.4% (0.4% to 6.5%) |
| 6 | Sleepy Owl | Best pairs: Snip and Snip, Gnome or Pebble; Gnome and Gnome or Magpie | 359,414,789 to 359,417,099 | 0% (0%) |
| 6 | Sleepy Owl | Worst pair: Magpie and Magpie | 358,312,937 | 0.24% (0.4%) |
| 7 | Twin Squirrels | None | 215,419,767 | 52.5% (66.8%) |
| 7 | Twin Squirrels | One of Snip, Gnome, Magpie | 355,322,117 to 358,917,989 | 2.9% to 4.1% (2.2% to 10.7%) |
| 7 | Twin Squirrels | Pebble | 348,395,414 | 19.9% (25.2%) |
| 7 | Twin Squirrels | Snooze | 320,021,789 | 32.5% (41.5%) |
| 7 | Twin Squirrels | Best pair: Snip and Snip | 359,417,099 | 0.05% (0.4%) |
| 7 | Twin Squirrels | Worst pair: Pebble and Snooze | 358,755,029 | 5.8% (11.3%) |

- **Almost every hand finds an answer more often than on 6 points.** With no charm the Sleepy
  Owl's Snooze still wins 30.6% of the player's won positions, and the Twin Squirrels' Twin Spin
  52.5%. Two hands go the other way: a Gnome alone against the Sleepy Owl (0.6%, from 0.4%) and a
  Snip alone against the Twin Squirrels (4.1%, from 2.2%).
- **Against the Sleepy Owl, two charms answer everything** but a few pairs, the worst Magpie and
  Magpie at 0.24%. The pairs holding a Pebble with Snip or Gnome are at 0% or next to it.
- **Against the Twin Squirrels, every pair with a Snip leaves about 0.1% or less.** A Pebble or a
  Snooze alone is still a poor answer (19.9%, 32.5%), and the two together are the worst pair
  (5.8%), then Pebble and Pebble (4.5%).

The 35 hands take about 40 s on an Apple M1 with JDK 21, and up to 0.7 GB of memory. A test pins
the Sleepy Owl with no charm and the Twin Squirrels against two Snips.

**One use against a whole round.** The table counts one announcement. Several tricks come more
than once a round: the Gnome Gang every 4th turn, Magpie two lines in round 3.
`CharmSolver` can't announce, so `cli tricks` also bounds a whole round from the boss's side: from
the empty board, the boss holds 1 to 3 uses of its trick's charm and plays each whenever it likes,
unannounced (a Gnome may move any line). If the player wins there, they win against the announced
trick too. If they lose, announcing might still save them. The player's result with no charm, a
Snip, a Gnome, Snip and Gnome, or two Snips:

- **Fewer uses than the player's charms:** the player wins moving first or second, every time.
- **As many:** the player wins moving second and loses moving first, as in Sim without charms,
  with four exceptions. A Snooze loses to one Snip or one Gnome from either side. Two Gnome uses
  lose to two Snips from either side. One Magpie beats one Gnome, and two Magpies or two Twin
  Spins beat two Snips, from either side.
- **More uses:** the boss wins from either side, except three Gnome uses against two Snips, where
  the player wins moving second.

So unannounced, the Gnome Gang (two or more moves a round) beats a player with one charm from
either side. So does Magpie: its one line beats a Gnome, and its two in round 3 beat either charm. Whether announcing gives the player those rounds back is
in [Measured: the boss rounds](#measured-the-boss-rounds).

The whole 6-point bench, 53 hands and 70 bounds, takes about 18 s.

### Searching a boss round

`AnnouncedSolver(board, script)` proves a whole boss round: `CharmSolver`'s search, with the
boss's trick announced one turn ahead. `outcome(state, boss)` gives win, loss or draw for the side
to move, from the start of a round of `script`. It doesn't count lines to the end: stopping at the
first winning choice makes it fast.

**The script.** `BossScript(charm, uses, every, opponentsLinesOnly)` is a limit on the trick, not
a timetable. The boss picks when to use it and on what, within the limit, so a round it proves won
is won against any boss that keeps to the script.

- `uses`: how many times a round, or none for no limit.
- `every`: counted in the boss's own turns. The trick comes on the boss's `every`th turn of the
  round at the earliest, and each later use at least `every` turns after the one before. 1 means
  any turn.
- `opponentsLinesOnly`: a Gnome that moves only the player's lines, as the Gnome Gang's does.

**Announcing.** On a turn the boss draws a line, it may announce the trick, with a mark on a
target that is legal once that line is drawn. Using an ordinary charm announces nothing. On its
next turn the boss uses the trick on the mark instead of a line. The player answers on the turn
between, knowing the mark.

- **A broken mark fizzles**
  ([decision 0009](decisions/0009-a-broken-mark-fizzles.md)): if the player's answer makes the
  mark illegal, the trick is spent and the boss draws a line instead. A player's Twin Spin, which
  doubles the boss's turn, makes it fizzle too. A use that fizzles counts as a use.
- The boss may announce again with the line it draws when a trick fizzles, if the script allows.
- Ordinary charms in either hand are used as `CharmSolver` uses them, unannounced. The boss's hand
  can't hold a charm of its trick's kind.

Positions with no mark pending are remembered and folded as `CharmSolver` folds them. Positions
with a mark pending are searched each time they are met; each is one turn away from a remembered one.

**Checks.** Tests compare the search with `CharmSolver` when the script allows no use, on 4, 5 and
6 points with charms in both hands. They also compare it with the same rules written a second way
in the test, through `GameState` alone, counting the boss's turns one by one: on 4 and 5 points,
with Snip, Gnome, Magpie and Pebble as tricks and in hand. Announcing never helps the boss: against
a boss holding as many unannounced charms as its trick has uses, the player never does better.

### Measured: the boss rounds

From `cli rounds`, on 6 points: each launch boss's round from the empty board, against each hand
the player can bring (the hands of [Measured: the boss tricks](#measured-the-boss-tricks)). The
player's result with perfect play by both sides. The boss is at full strength: it uses its trick
whenever and wherever is best for it, within its script. The scripts, from
[`design/worlds.md`](design/worlds.md):

| World | Boss | Rounds | Script |
| --- | --- | --- | --- |
| 1 | Thistle | Every round, and the mini-boss | 1 Snip of its own lines |
| 3 | Gnome Gang | Rounds 1 and 2 | A Gnome on one of the player's lines, every 4th turn |
| 3 | Gnome Gang | Round 3 | The same, every 3rd turn |
| 4 | Magpie | Rounds 1 and 2, and the mini-boss | 1 Magpie of its own lines |
| 4 | Magpie | Round 3 | 2 Magpies, every 4th turn |

"Every 4th turn" counts the boss's own turns: the trick's first use on turn 4 at the earliest,
then turns 8, 12 and so on at the earliest. A boss gets at most about 9 turns in a 6-point game,
so Magpie's round 3 can't hold a third line.

| World | Boss | Rounds | Player's hand | Player first | Player second |
| --- | --- | --- | --- | --- | --- |
| 1 | Thistle | Every round | None | Loss | Loss |
| 1 | Thistle | Every round | Snip | Loss | Win |
| 3 | Gnome Gang | Rounds 1 and 2 | None | Loss | Loss |
| 3 | Gnome Gang | Rounds 1 and 2 | Snip | Win | Win |
| 3 | Gnome Gang | Round 3 | None | Loss | Loss |
| 3 | Gnome Gang | Round 3 | Snip | Win | Win |
| 4 | Magpie | Rounds 1 and 2 | None | Loss | Loss |
| 4 | Magpie | Rounds 1 and 2 | Snip | Loss | Win |
| 4 | Magpie | Rounds 1 and 2 | Gnome | Win | Win |
| 4 | Magpie | Round 3 | None | Loss | Loss |
| 4 | Magpie | Round 3 | Snip | Loss | Loss |
| 4 | Magpie | Round 3 | Gnome | Win | Win |

- **With no charm, every round is lost** from either side, as the single announcements in
  [Measured: the boss tricks](#measured-the-boss-tricks) suggest.
- **Thistle against the Snip of [decision 0008](decisions/0008-thistle-fights-give-a-snip.md)** is
  Snip against Snip: the player wins moving second, as in Sim without charms.
- **The Gnome Gang loses to a Snip from either side, in every round.** It can move only the
  player's lines, and the player sees each move a turn ahead. Unannounced and free to move any
  line, two Gnome uses beat a Snip from either side.
- **Magpie loses every round to a Gnome, from either side**
  ([decision 0010](decisions/0010-magpie-hands-over-fewer-lines.md)). A Snip wins its single line
  moving second, as in Sim without charms, but not round 3's two. Unannounced, one Magpie beats a
  Gnome: seeing the line a turn ahead is what lets the player answer it.

The whole command takes about 1 s on an Apple M1 with JDK 21. A test pins every result above.

## The computer

`Computer(settings, seed)` plays one side. `move(state)` gives its action at once, or within its
time limit when it holds out with pebbles on 7 points (below); the 400 to 1,200 ms of "thinking"
on screen is the app's job.

**Memory.** A computer's solvers, and every position they have valued, live in a `ComputerMemory`
that lasts as long as the computer, so the app keeps one computer for the session. Its first move
on 6 or 7 points solves the whole game, about 20 ms on 6 points and 0.3 s on 7; every later move
reads memory. `Computer(settings, seed, memory)` lets computers share one memory. Values never
change, so they play exactly as they would with their own; only the first pays for the search.
The dial bench shares one memory among the games of a cell.

**The dial.** `ComputerSettings(bestMoveShare, earlyBestMoveShare, holdsOut)` holds k as a plain
number from 0 to 1, and a second k for the first third of the game, when mistakes cluster. The
first third lasts while fewer than a third of the lines that were free at the start have been
drawn: the first 5 lines on an empty 6-point board. Each turn the computer draws a best line with
probability k, and a random safe line otherwise. It closes its own triangle only when no safe line
is left.

**What a best line is.** A safe line that keeps the best result perfect play can reach: a win if
any line wins, else a draw, else any safe line. Among best lines it picks one at random. Winning
or drawing, it doesn't try to end the game fast or slow.

**Holding out.** `holdsOut` is the level field `computer.holdsOut`, off by default and on for
bosses and World 8 ([decision 0005](decisions/0005-bosses-hold-out-when-losing.md)). With it on, a
best line in a losing position is one of the safe lines that put off the loss longest (the most
lines to the end), picked at random among equals. Winning and drawing positions play the same
either way. The dial table in [`start-here.md`](start-here.md#the-difficulty-dial) was measured
with the switch off.

**Where values come from.** One folded solver on 6 points, with or without pebbles
([decision 0007](decisions/0007-six-point-table.md)), and one on 7 points
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)); the plain solver on
4 and 5 points, where a whole game is 11,793 positions or fewer. The computer sees through fog and
doesn't use charms.

**7 points with pebbles.** A computer that doesn't hold out knows only win, loss or draw there,
which is all a best line needs. To pick a line, it tries its safe lines in a random order and
stops at the first that wins. That picks each winning line as often as choosing among all of them
would, but proves only one, which takes about half the time. If no line wins, it takes the first
that draws, else the first safe line. `bestLines`, which lists every best line, still proves them
all. This is "win or loss only".

A computer that holds out needs lines to the end, which can take seconds to search after a pebble
lands early in the game. A 7-point level that holds out has no start pebbles
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)), but a Pebble charm
can put one down during the game. Then the computer holds out within a time limit
([decision 0011](decisions/0011-holding-out-after-a-pebble-on-7-points.md)):

- `Computer(settings, seed, memory, holdOutTimeLimit)` sets the limit for one move. The app gives
  1.2 s, the top of the thinking shown on screen. The default is no limit, so tests and benches
  play exactly.
- The search stops when the limit passes. Every position it valued stays in memory, so the next
  move carries on from there. A position goes into memory only once its value is known, so
  stopping loses nothing.
- If the search hasn't finished, the computer plays that move win or loss only, and counts it in
  `winOrLossOnlyMoves`. Once the search has finished, it holds out as on every other board, and
  picks exactly the line it would with no limit.
- The win-or-loss-only line can't be stopped part way, so a move runs in three steps that keep it
  within the limit: the search for a quarter of the limit, which is enough for most positions and
  for any position already in memory; if it hasn't finished, the win-or-loss-only line; then the
  search again in the time left. The win-or-loss-only search takes the result of every position
  the search has already valued, so after the first quarter it usually takes tens of ms.
- A limit of zero values nothing new: the computer holds out only where memory already has every
  value it needs.
- A new pebble makes new positions, so it starts a new search under the same rule.
- `bestLines` has no limit: it lists every best line, for tests and tools.

**Seeds.** Every random choice comes from the seed and the turn number. The same seed and the same
opponent's lines give the same game, and asking twice in one position gives the same answer. The
one exception is the time limit with pebbles on 7 points: a slower machine, or more in memory, can
change whether the search finishes in time, and so the line.

### Measured

From `cli bench dial` (seed 1) on an Apple M1 with JDK 21: a careful beginner (a random safe line,
or any line when none is safe) against the computer, 4,000 games per cell, on 6 points. The table
in start-here in brackets. A test runs the same bench and fails if any cell is more than 3 points
off.

| k | Beginner wins moving first | Beginner wins moving second |
| --- | --- | --- |
| 0% | 50.0% (51%) | 48.7% (51%) |
| 25% | 39.7% (40%) | 41.0% (39%) |
| 50% | 28.0% (27%) | 30.8% (29%) |
| 75% | 13.4% (13%) | 20.4% (21%) |
| 90% | 6.1% (5%) | 15.0% (14%) |
| 100% | 0.0% (0%) | 11.0% (11%) |

The whole bench, 48,000 games, takes about 1.5 s.

### Measured, holding out

From `cli bench dial --hold-out` (seed 1), the same bench and the same beginner with the switch on.
The switch-off numbers from the table above in brackets. A test fails if the beginner moving second
wins 3% or more at k = 100%.

| k | Beginner wins moving first | Beginner wins moving second |
| --- | --- | --- |
| 0% | 50.0% (50.0%) | 48.7% (48.7%) |
| 25% | 39.7% (39.7%) | 39.2% (41.0%) |
| 50% | 27.8% (28.0%) | 26.2% (30.8%) |
| 75% | 13.5% (13.4%) | 13.6% (20.4%) |
| 90% | 6.2% (6.1%) | 6.6% (15.0%) |
| 100% | 0.0% (0.0%) | 1.7% (11.0%) |

Where the beginner moves second, the computer moves first and starts in a losing position, so
holding out matters, more the higher k is. Where the beginner moves first, the computer is winning
from the start and holding out rarely comes into play: every cell moves by less than half a point.

### Measured, 7 points

From `cli bench seven` (seed 1) on an Apple M1 with JDK 21. The careful beginner against a perfect
computer (k = 100%) on 7 points, 1,000 games per cell, one computer per cell: the beginner's wins,
and how many lines a game lasts on average. All 4,000 games take about 1.5 s.

| Computer | Beginner moving first | Beginner moving second |
| --- | --- | --- |
| Doesn't hold out | 0.0%, 18.2 lines | 22.1%, 17.9 lines |
| Holds out | 0.0%, 18.2 lines | 13.3%, 18.1 lines |

Moving second, the computer never loses. Moving first, it starts in a losing position, and the
beginner wins 22.1%, twice the 11.0% on 6 points. Holding out cuts that to 13.3% (1.7% on 6
points). Both rows play the same beginner. Tests check that the computer moving second never loses
in 1,000 games, with the switch on or off, and that holding out cuts the beginner's wins.

With pebbles, on the 8 layouts above. Each cell is the longest call, in milliseconds. First move:
a new computer on the empty board. First reply: a new computer after each possible first line.
Later: every later move in 20 games against the beginner, with one computer. Every best line:
`bestLines` on the same positions as the first two.

| Pebbles | First move | First reply | Later | Every best line |
| --- | --- | --- | --- | --- |
| 0-1 | 55 | 51 | 48 | 112 |
| 0-1 0-2 | 60 | 50 | 48 | 159 |
| 0-1 2-3 | 14 | 103 | 82 | 178 |
| 0-1 0-2 0-3 | 25 | 21 | 15 | 64 |
| 0-1 1-2 2-3 | 30 | 77 | 24 | 172 |
| 0-1 1-2 0-2 | 17 | 23 | 16 | 39 |
| 0-1 2-3 4-5 | 78 | 124 | 148 | 283 |
| 0-1 0-2 0-3 0-4 | 8 | 13 | 9 | 20 |

Every move takes under 0.15 s, and even listing every best line under 0.3 s. The slowest moves come
when the computer is winning: to prove a line wins, it must search every reply to it.

### Measured, a Pebble charm on 7 points

From `cli bench pebble` (seed 1) on an Apple M1 with JDK 21: a check of the computer as built,
for [decision 0011](decisions/0011-holding-out-after-a-pebble-on-7-points.md). 500 games between
the careful beginner and World 6's boss (holding out); on a random one of its turns, the beginner
puts a pebble on a random free path. From each position, one game to the end at k = 70% and one
at k = 100%, the boss searching at most 1.2 s a move, with a new memory, as when it meets its
first pebble. Times in ms, at k = 100%:

| Lines drawn | Games | First move: median | 90% | Longest | Later moves: longest | Win or loss only: 0 moves | 1 | 2 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 to 3 | 124 | 1,200 | 1,201 | 1,202 | 1,200 | 17 | 106 | 1 |
| 4 to 7 | 102 | 160 | 754 | 1,200 | 0 | 102 | 0 | 0 |
| 8 to 11 | 115 | 4 | 13 | 21 | 0 | 115 | 0 | 0 |
| 12 to 21 | 159 | 2 | 2 | 4 | 0 | 159 | 0 | 0 |
| All | 500 | 7 | 1,200 | 1,202 | 1,200 | 393 | 106 | 1 |

- At k = 70% the boss plays win or loss only for no move in 414 games and one in 86. The longest
  move takes 1,201 ms.
- From 8 lines drawn on, the search always finishes within the first move.
- A pebble in the first 3 lines almost always costs one move win or loss only: the search there
  takes about 1.9 s, more than one move's limit. Now and then it costs two, when the boss's two
  moves don't leave the search enough time.
- The bench's targets, over all 1,012 games (both k and the 12 earliest positions, each played
  once at k = 100%): every boss move under 1.3 s in at least 99% of games (100%), at most one move
  win or loss only in at least 99% (99.9%), and never more than two (at most 2).
- The times depend on the machine being free. On a busy machine some moves run past 1.3 s (up to
  3.5 s in one run), and a slower search finishes in time less often: one game had 3 moves win
  or loss only.
- The beginner wins 45.8% of the games at k = 70%, 33.0% at k = 100%.

The same bench times a computer that doesn't hold out, as on World 6's other levels, where every
move is a win-or-loss-only search. One game from each of the 500 positions and the 12 earliest, at
k = 100%, so it searches on every move, with a new memory. Times in ms:

| Lines drawn | Games | First move: median | 90% | Longest | Later moves: longest |
| --- | --- | --- | --- | --- | --- |
| 0 to 3 | 124 | 37 | 92 | 192 | 59 |
| 4 to 7 | 102 | 6 | 19 | 178 | 6 |
| 8 to 11 | 115 | 2 | 3 | 3 | 0 |
| 12 to 21 | 159 | 2 | 2 | 5 | 0 |
| All | 500 | 2 | 49 | 192 | 59 |
| 0 to 2, every position | 12 | 55 | 66 | 73 | 26 |

- Every move takes under 0.2 s, against a target of 0.5 s (G-12's target for pebbles on 7 points),
  which the bench checks with its others.
- Trying lines in index order instead, the same computer takes up to 0.7 s for a first move and
  0.55 s for a later one: the line order above is what keeps it under the target. Those slow
  positions are slow every time, from the search itself; garbage collection pauses for under 1 ms.
- The boss's win-or-loss-only fallback runs the same search, so it is at least as fast.

The whole bench takes about 7 minutes.

## The level bench

Sim's part of the level checker and the difficulty bench
([decision 0004](decisions/0004-poc-go-without-a-human-test.md)). The level file, the CI check of
every level, stars and boss rounds come from the core after the move into the series repository; G-19 joins them to this code.

**The input** is `LevelSetup`, a plain Kotlin value with Sim's level fields: points, who draws
first, the player's and the computer's start lines, pebbles, fogged computer lines, the
computer's `ComputerSettings` (k, early k, holds out), the charms each side holds, and whether a
draw passes. The player is `Player.RED` and the computer `Player.BLUE`: the engine's names for the
two sides, not their colours, which on screen are Ember and Moss. A level here is one game.

**The proof.** `LevelBench(level).prove()` is the level's value for the player when both sides
play perfectly with their charms, from `CharmSolver`, with the fog lifted. The level can be won
if that value is a win. The computer plays at full strength and uses its charms without
announcing them, which is harder for the player than the game is.

**The stand-ins.** `StandIn.WEAK`, `AVERAGE` and `STRONG` play a best move with probability 0,
0.5 and 0.9, and a random safe line otherwise. None closes its own triangle while it has a safe
line, or while it holds a charm it can use instead. When to use a charm:

- **A best move**, while it holds a charm other than Firefly, is the `CharmSolver`'s best action,
  counting both sides' charms, by result only: a win, else a draw, else a loss. A safe line comes
  first. A charm is used only when it keeps a result no safe line keeps. Without such a charm, a
  best move is the computer's best line.
- **A random move with no safe line left** uses a random charm it can, on a random target.
- **A Firefly** is spent on the first turn the stand-in would play a random line, if it marks
  fewer lines than the stand-in has safe lines. It then draws one of the marked lines.

**Fog.** The stand-ins see through fog, as the proof does. Fog hides only the computer's lines, and
a player always sees their own, so a player who reasons knows every grey line is the computer's.
Fog takes away quick reading of the board, which a simulated player can't measure; the closed
test can. Counting fogged lines as owned by nobody would be wrong: with three fogged lines the
stand-in would reason about a board with three pebbles, where perfect play draws, so every safe
line would look as good as any other. Measured that way, on a level the strong stand-in passes
98.3% of without fog, all three stand-ins passed about 77%.

**The computer** in the games is `Computer` at the level's settings, the same opponent as in the
app. When the level gives the computer charms, it plays by the stand-ins' rule at its own k, until
boss scripts come from the core.

**Games** are seeded: `run(standIn, games, seed)` gives each stand-in its own seeds, and the same
seed plays the same games. All games of a bench share one `BenchMemory`, so each search is paid
for once.

### Measured

From `cli bench level` (seed 1, 1,000 games per stand-in) on an Apple M1 with JDK 21. Each cell is
the share of games passed.

| Level | Proof | Weak | Average | Strong | Time |
| --- | --- | --- | --- | --- | --- |
| Empty 6 points, the computer first, k = 50% | Win in 15 | 28.1% | 58.4% | 90.4% | 0.3 s |
| Empty 6 points, you first with a Snip, k = 20% | Win in 15 | 93.7% | 97.4% | 99.3% | 0.3 s |
| Pebble 0-1, you first with a Snip and a Pebble, k = 30% | Win in 12 | 90.7% | 95.5% | 99.4% | 0.7 s |
| Empty 5 points, you first, k = 20%, a draw passes | Draw | 57.1% | 74.8% | 95.2% | 0.1 s |
| Empty 7 points, the computer first, k = 60% (300 games) | Win in 19 | 45.0% | 61.0% | 89.0% | 0.5 s |
| Empty 6 points, the computer first with a Magpie and a Gnome, you with a Snip, k = 50% (500 games) | Loss in 13 | 13.0% | 16.2% | 17.4% | 1.2 s |

The weak stand-in's 28.1% in the first row matches the dial table's 29% for the careful beginner
moving second at k = 50%: with no charm, the weak stand-in is that beginner.

## The daily puzzles

One "win in 2" puzzle a day ([`start-here.md`](start-here.md#the-daily-puzzle)). The puzzles are
a fixed list, made by `cli puzzles --write` and shipped in the engine as the resource
`sixthstone/engine/puzzles.txt`. `Puzzle.load()` reads it in order. Which puzzle a date gets, the
streak and sharing come from the core's day clock and daily frame, which read the list in its
order.

**What a puzzle is.** `PuzzleChecker.answer(state)` gives a position's one winning action, or null
if the position is no puzzle:

- Each side has drawn at least 2 lines, and the side to move has at least 3 safe lines.
- Exactly one action wins with perfect play: a line, or a use of a charm in hand.
- That action wins within 2 of the mover's own turns, whatever the opponent does: after it and any
  reply, the mover has a move after which every reply closes the opponent's triangle. Without
  charms, that is a win in 4 lines or fewer.
- **With a charm in hand**, the side to move can also keep the charm and use it later, so several
  actions usually win, only more slowly. A charm puzzle therefore asks for exactly one action that
  wins within 2 turns, and that action must be the charm. A line that also wins in 2 means the
  position is no charm puzzle: a puzzle doesn't hand over a charm it doesn't need.

Two puzzles are the same if one is the other with the points renumbered. `PuzzleChecker.shape`
gives the same text for both: the board, the charm, and the folded position.

**The search.** `cli puzzles` tries every position both sides reach on 5, 6 and 7 points without
closing their own triangle, one per family of renumberings. Pebble puzzles are the 6-point positions
with pebbles on 1 or 2 of the free lines. Charm puzzles are the 6-point positions with one charm
in the mover's hand: Snip, Gnome, Magpie, Pebble, Snooze or Twin Spin. Firefly changes nothing on
the board, so it makes no puzzle. From `cli puzzles` on an Apple M1 with JDK 21:

| Kind | Puzzles | Positions before folding | In the list |
| --- | --- | --- | --- |
| 6 points | 167 | 114,840 | 167 |
| 5 points | 17 | 1,920 | 17 |
| 7 points | 2,297 | 11,135,040 | 328 |
| 6 points, 1 or 2 pebbles | 4,174 | not counted | 328 |
| 6 points, a charm in hand | 255: Magpie 217, Gnome 23, Snip 8, Pebble 5, Twin Spin 2 | not counted | 255 |

The 6-point count matches start-here's appendix, and a test pins it. The whole search takes about
4 s.

**The list** holds 1,095 puzzles, three years of days, with no shape twice. It takes every 6-point,
5-point and charm puzzle, and fills the rest half from 7 points and half from pebbles. Each kind is
spread evenly through the list, so any 10 puzzles in a row hold at least 3 kinds. Each kind's
puzzles are shuffled, and each puzzle's points are renumbered at random, so the positions don't
all look alike on screen. The shuffles use SplitMix64, written out in the CLI with a test of its
published outputs, so the list never depends on a library's random generator. The same code always
makes the same list.

**The file** has one puzzle per line. Lines starting with `#` are comments. Fields with nothing in
them are left out, and fields come in this order:

```
points=6 move=B red=0-1,0-4,1-5,2-3,4-5 blue=0-3,1-3,2-4,3-5 pebbles=2-5,3-4 answer=0-2
points=6 move=R red=0-2,0-4,2-5,3-4,3-5 blue=0-5,1-3,1-5,2-3,4-5 charm=snip answer=snip:0-4
```

| Field | Meaning |
| --- | --- |
| `points` | The board: 5, 6 or 7 points |
| `move` | The side to move, `R` (`Player.RED`) or `B` (`Player.BLUE`). `R` drew first, so `R` is to move when both sides have drawn as many lines, and `B` when `B` has drawn one fewer |
| `red`, `blue` | Each side's lines, as point pairs: `red` for `Player.RED`, `blue` for `Player.BLUE` |
| `pebbles` | Lines under a pebble |
| `charm` | The one charm the side to move holds. The other side holds none |
| `answer` | The winning action, as a game record writes it: a line (`0-2`) or a charm use (`snip:0-4`, `gnome:3-4>3-5`, `twin-spin`) |

**Tests** check that the list has at least 730 puzzles with no shape twice, re-check every puzzle
with the solver, and pin the first 30 lines. A CLI test checks that the search makes exactly the
shipped file. A released line must never change or move. To lengthen the list later, add puzzles
at its end and change that test to compare only the lines the search made before.

## Commands

```sh
cli/build/install/cli/bin/cli play      # play a game against the computer (options: cli help)
cli/build/install/cli/bin/cli play --hold-out  # against a computer that holds out when losing, like a boss
cli/build/install/cli/bin/cli solve 6   # result, positions searched, time (4 to 7 points)
cli/build/install/cli/bin/cli solve 7 --pebbles 0-1,0-2  # the same with pebbles
cli/build/install/cli/bin/cli table 6   # searching 6 points during play, and searches with pebbles
cli/build/install/cli/bin/cli table 7   # a 7-point table's cost, beside searching during play
cli/build/install/cli/bin/cli bench dial  # the dial table, measured
cli/build/install/cli/bin/cli bench dial --hold-out  # the same, with the computer holding out
cli/build/install/cli/bin/cli bench level --first computer --your-charms snip  # prove a level, then play it with the three stand-ins (options: cli help)
cli/build/install/cli/bin/cli bench seven  # a perfect computer on 7 points, and its times with pebbles
cli/build/install/cli/bin/cli bench pebble  # a Pebble charm mid-game against World 6's boss on 7 points, as built: move times, moves played win or loss only (about 7 minutes)
cli/build/install/cli/bin/cli charms    # every charm but Firefly in lost 6-point positions, and as a free extra action
cli/build/install/cli/bin/cli charms 7  # the same on 7 points (about 18 s)
cli/build/install/cli/bin/cli tricks    # each boss's announced trick against the hands the player can bring
cli/build/install/cli/bin/cli tricks 7  # the Sleepy Owl's and the Twin Squirrels' tricks on 7 points (about 40 s)
cli/build/install/cli/bin/cli rounds    # each launch boss round proved from the empty board, with each hand
cli/build/install/cli/bin/cli puzzles   # every daily puzzle of each kind, and the list made from them
cli/build/install/cli/bin/cli puzzles --write engine/src/main/resources/sixthstone/engine/puzzles.txt  # write the list
```
