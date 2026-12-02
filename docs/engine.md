# The engine

The `engine` module holds Sixth Stone's rules, solver and computer opponent as plain Kotlin, package
`sixthstone.engine`. This page explains the solver, the 6-point table and the computer. The rules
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

The solver sees through fog and ignores charms. It works on any board, with any pebbles, and with
start lines that no game would reach by turns (for example three lines for one side and none for
the other).

`OutcomeSearch(board)` is the reference solver from start-here, as written: it knows only win, loss
or draw, and stops at the first line that wins. It searches far fewer positions. Its counts are the
ones start-here quotes as "positions searched".

### Folding the renumberings

`FoldedSolver(board)` answers the same calls as `Solver`, and `outcome` as `OutcomeSearch` does,
but keeps one entry for a position and every renumbering of its points. That is what makes 7
points possible: a 7-point position has 5,040 renumberings
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)).

To find a position's entry, it gives each point a fingerprint that renumbering can't change: how
many lines of each side and pebbles meet there, and the same for its neighbours. It puts the
points in order of fingerprint and tries every order of the points whose fingerprints are equal.
The smallest key wins. This tries a handful of orders instead of all 5,040. Tests check that every
renumbering gives the same key, and that every 6-point position folds into exactly the 6,617
entries of the 6-point table.

**With pebbles.** Pebbles never move during a search, so only the renumberings that leave every
pebble where it is can turn one of its positions into another. There are few of them: 12 for
pebbles on 0-1 1-2 2-3 of 7 points, 48 for most layouts, 240 at most. When there are 48 or fewer,
the solver tries each of them through lookup tables instead of using fingerprints. On the 7-point
layouts below that have 48 or fewer, it is two to four times faster. It joins exactly the same positions, so every count
stays the same. With more than 48, the pebbles leave many symmetries, which the fingerprints find
faster. Tests check that both ways join the same positions.

### Measured

From `cli solve 4` to `cli solve 7` on an Apple M1 with JDK 21. Tests pin every count.

| Board | Result | Reference search | Full search, with lines to the end | Both, folded |
| --- | --- | --- | --- | --- |
| 4 points | Draw (in 6 lines) | 247 positions, under 0.01 s | 247 positions, under 0.01 s | 18 and 18 positions |
| 5 points | Draw (in 10 lines) | 10,758 positions, 0.01 s | 11,793 positions, 0.01 s | 114 and 136 positions |
| 6 points | Second player wins (loss in 15 for the first) | 112,096 positions, 0.04 s | 1,350,022 positions, 1.1 s | 988 and 2,250 positions, 0.02 s |
| 7 points | Second player wins (loss in 19 for the first) | 10,355,867 positions, 2.5 s | Runs out of memory: 359,421,531 positions | 24,242 positions, 0.04 s; 77,608 positions, 0.24 to 0.37 s |

The full 6-point search meets exactly the 1,350,022 positions both sides can reach without closing
their own triangle. On 7 points that number is 359,421,531, found by unfolding the folded search.

With pebbles on 7 points (`cli solve 7 --pebbles 0-1,0-2`), folding saves less, because pebbles
break the symmetry. These 8 layouts of 1 to 4 pebbles take the shapes start-here's
[Pebbles and draws](start-here.md#pebbles-and-draws) tries on 6 points, and 4 around one point.
Every one is a second-player win. Times are for the first search in a new process.

| Pebbles | Win or loss only, folded | Full, folded |
| --- | --- | --- |
| 0-1 | 36,768 positions, 0.04 s | 688,562 positions, 2.0 s |
| 0-1 0-2 | 30,291 positions, 0.02 s | 1,434,215 positions, 3.5 s |
| 0-1 2-3 | 80,638 positions, 0.06 s | 1,499,339 positions, 3.7 s |
| 0-1 0-2 0-3 | 25,103 positions, 0.01 s | 774,634 positions, 1.4 s |
| 0-1 1-2 2-3 | 152,701 positions, 0.05 s | 2,381,059 positions, 2.3 s |
| 0-1 1-2 0-2 | 5,895 positions, 0.01 s | 210,029 positions, 0.7 s |
| 0-1 2-3 4-5 | 203,802 positions, 0.21 s | 665,341 positions, 1.6 s |
| 0-1 0-2 0-3 0-4 | 19,278 positions, 0.01 s | 227,930 positions, 0.5 s |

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

## The 6-point table

On the phone, 6-point values come from a table, not a search. `SixPointTable.load()` reads it, and
`value(state)` or `value(mine, theirs)` answers for any 6-point position without pebbles.

**What it holds.** Every way to share lines between the two sides with no triangle in either
colour, whatever the counts. So it also answers for a level's start lines and for positions a charm
creates, not only for positions reached by turns.

**Folding.** Renumbering the points doesn't change how a position plays. Each position has 720
renumberings (relabellings); the table keeps only the one with the smallest key. A lookup computes
that smallest key (all 720 renumberings, a few table lookups each), then finds it by binary search.
Every 6-point position folds into **6,617** entries.

**How it is built.** The Gradle task `:engine:sixPointTable` runs the generator in
`engine/src/tablegen`, which solves every folded position and writes
`sixthstone/engine/six-points.bin` into the engine's resources. It runs with every build of the
engine whose code changed and takes about 1.3 s. The file is not checked in. A test checks that the
shipped file is the one the builder writes, and that the table agrees with the solver on 10,000
random positions from games and 2,000 uneven ones.

**File format.** Big-endian.

| Bytes | What |
| --- | --- |
| 4 | `SIX1`, the format |
| 4 | n, the number of entries |
| 4 × n | The keys, in increasing order: the mover's 15 lines above the other side's 15 |
| n | The values, one byte each: outcome × 32 + lines to the end (outcome 0 win, 1 loss, 2 draw) |

### Measured

From `cli table` on an Apple M1 with JDK 21, three runs.

| | |
| --- | --- |
| File size | 33,093 bytes (8 header + 6,617 × 5) |
| Load time, first in the process | 22 to 33 ms, most of it loading classes and building the 720 renumberings |
| Load time, after that | 2.5 to 3.5 ms |
| One lookup | 12 µs on average, over 100,000 positions from random games |
| Memory once loaded | About 33 KB of entries and 280 KB of renumbering tables |

A computer turn looks up at most 15 lines, so a full turn of lookups costs well under a
millisecond.

On Android the file travels inside the engine's jar and loads the same way. If reading Java
resources turns out slow there, the app can ship the file as an asset and pass its stream to
`SixPointTable.read`.

### Search or table

[Decision 0007](decisions/0007-six-point-table.md) drops the table: the folded solver searches 6
points during play, as on 7 points. `cli table 6` measures both ways, and the plain and folded
searches with pebbles. From `cli table 6` on an Apple M1 with JDK 21, with a new folded solver for
each of 200 games against a careful beginner:

| | Folded search | Table |
| --- | --- | --- |
| The computer's first move, first in a new process | 20 to 29 ms | 10 ms to load (`cli table`) |
| The computer's first move | 5 ms on average | 1.2 to 1.5 ms to load |
| Every later computer turn | 5 to 6 µs on average | 40 to 49 µs on average |

## The computer

`Computer(settings, seed)` plays one side. `move(state)` gives its action at once; the 400 to
1,200 ms of "thinking" on screen is the app's job.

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

**Where values come from.** The 6-point table on 6 points without pebbles; the solver on 4 and 5
points and on 6 points with pebbles; the folded solver on 7 points
([decision 0006](decisions/0006-seven-points-solved-and-searched-in-play.md)). The computer sees
through fog and doesn't use charms.

**7 points.** A computer keeps one folded solver for its whole life, so the app keeps one computer
for the session. Its first 7-point move solves the whole game, about 0.3 s; every later move reads
memory. With pebbles it knows only win, loss or draw, which is all a best line needs when it
doesn't hold out. To pick a line there, it tries its safe lines in a random order and stops at the
first that wins. That picks each winning line as often as choosing among all of them would, but
proves only one, which takes about half the time. If no line wins, it takes the first that draws, else the
first safe line. `bestLines`, which lists every best line, still proves them all. A computer that
holds out refuses 7 points with pebbles, with a message naming decision 0006: holding out needs
lines to the end, which take seconds to search there.

**Seeds.** Every random choice comes from the seed and the turn number. The same seed and the same
opponent's lines give the same game, and asking twice in one position gives the same answer.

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

The whole bench, 48,000 games, takes about 6 s.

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
| 0-1 | 34 | 58 | 145 | 221 |
| 0-1 0-2 | 40 | 20 | 66 | 132 |
| 0-1 2-3 | 50 | 184 | 133 | 328 |
| 0-1 0-2 0-3 | 17 | 16 | 18 | 74 |
| 0-1 1-2 2-3 | 42 | 122 | 37 | 186 |
| 0-1 1-2 0-2 | 10 | 10 | 17 | 47 |
| 0-1 2-3 4-5 | 184 | 283 | 170 | 473 |
| 0-1 0-2 0-3 0-4 | 16 | 22 | 19 | 39 |

Every move takes under 0.3 s, and even listing every best line under 0.5 s. The slowest moves come
when the computer is winning: to prove a line wins, it must search every reply to it.

## Commands

```sh
cli/build/install/cli/bin/cli play      # play a game against the computer (options: cli help)
cli/build/install/cli/bin/cli play --hold-out  # against a computer that holds out when losing, like a boss
cli/build/install/cli/bin/cli solve 6   # result, positions searched, time (4 to 7 points)
cli/build/install/cli/bin/cli solve 7 --pebbles 0-1,0-2  # the same with pebbles
cli/build/install/cli/bin/cli table     # the table's size, load time and lookup time
cli/build/install/cli/bin/cli table 6   # the 6-point table beside searching during play, and searches with pebbles
cli/build/install/cli/bin/cli table 7   # a 7-point table's cost, beside searching during play
cli/build/install/cli/bin/cli bench dial  # the dial table, measured
cli/build/install/cli/bin/cli bench dial --hold-out  # the same, with the computer holding out
cli/build/install/cli/bin/cli bench seven  # a perfect computer on 7 points, and its times with pebbles
```
