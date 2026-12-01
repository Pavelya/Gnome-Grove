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

### Measured

From `cli solve 4`, `cli solve 5` and `cli solve 6` on an Apple M1 with JDK 21. Tests pin every
count.

| Board | Result | Reference search | Full search, with lines to the end |
| --- | --- | --- | --- |
| 4 points | Draw (in 6 lines) | 247 positions, under 0.01 s | 247 positions, under 0.01 s |
| 5 points | Draw (in 10 lines) | 10,758 positions, 0.01 s | 11,793 positions, 0.01 s |
| 6 points | Second player wins (loss in 15 for the first) | 112,096 positions, 0.04 s | 1,350,022 positions, 1.1 s |

The full 6-point search meets exactly the 1,350,022 positions both sides can reach without closing
their own triangle. 7 points is G-04's question.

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
points and with pebbles. 7 points has no values until G-04, so there the computer always draws a
random safe line. The computer sees through fog and doesn't use charms.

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

## Commands

```sh
cli/build/install/cli/bin/cli play      # play a game against the computer (options: cli help)
cli/build/install/cli/bin/cli play --hold-out  # against a computer that holds out when losing, like a boss
cli/build/install/cli/bin/cli solve 6   # result, positions searched, time (4 to 6 points)
cli/build/install/cli/bin/cli table     # the table's size, load time and lookup time
cli/build/install/cli/bin/cli bench dial  # the dial table, measured
cli/build/install/cli/bin/cli bench dial --hold-out  # the same, with the computer holding out
```
