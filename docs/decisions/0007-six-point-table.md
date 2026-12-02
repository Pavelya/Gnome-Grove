# 0007: The 6-point table goes; the computer searches 6 points during play

**Date:** 2026-12-02 · **Status:** accepted

## Context

The engine ships a table of every 6-point position without pebbles (`six-points.bin`, 33 KB),
solved by a Gradle step whenever engine code changes ([`engine.md`](../engine.md#the-6-point-table)).
It exists because a plain search of 6 points meets 1,350,022 positions, too much memory for a
phone. The folded solver of [decision 0006](0006-seven-points-solved-and-searched-in-play.md)
keeps one entry for all 720 renumberings of the points, so the whole 6-point game is 2,250
positions. G-13 asked whether the table is still needed.

**Without pebbles.** From `cli table` and `cli table 6`, on an Apple M1 with JDK 21, three runs.
The search side is a new folded solver for each of 200 games against a careful beginner. On all
1,280 of the computer's turns, the search and the table gave the same values.

| | The table | The folded search, kept for the session |
| --- | --- | --- |
| First use in a new process | Load: 10 ms | First move: 20 to 29 ms; it solves the whole game |
| First move, the JVM already running | Load: 1.2 to 1.5 ms | 5 ms on average, 65 ms at most |
| Every later computer turn | 40 to 49 µs (about 5 µs a lookup) | 5 to 6 µs, from memory |
| Memory | About 310 KB: 33 KB of entries and 276 KB of renumbering tables | About 75 KB: 2,248 positions kept after a game |
| Start lines and positions a charm makes | Every position is in the table | Searched when met; all 6,617 positions take 50 to 66 ms |
| App size | 33,093 bytes | Nothing |
| Build | A step that solves the table, 1.1 to 2.0 s, whenever engine code changes | Nothing |
| Code | About 250 lines and 6 tests (2.9 s) | None of its own: the folded solver already serves 7 points |

After the first move the search is faster than the table, because a table turn renumbers every
candidate line 720 ways to find its entry. The table is faster only on the first move of a
session.

**With pebbles**, both ways search, and today the computer uses the plain search. The folded one
is 3 to 9 times faster and keeps 4 to 45 times fewer positions. From `cli table 6`, the computer's
first move on the empty board, each search new:

| Pebbles | Result | Plain search (today) | Folded search |
| --- | --- | --- | --- |
| 0-1 | Second player wins | 570,839 positions, 110 to 133 ms | 12,771 positions, 15 to 19 ms |
| 0-1 0-2 | Second player wins | 230,018 positions, 39 to 40 ms | 20,162 positions, 9 to 11 ms |
| 0-1 2-3 | Second player wins | 241,340 positions, 40 to 54 ms | 15,869 positions, 8 to 10 ms |
| 0-1 0-2 0-3 | Draw | 88,443 positions, 13 to 16 ms | 7,989 positions, 3 to 4 ms |
| 0-1 1-2 2-3 | Draw | 92,897 positions, 15 to 17 ms | 23,535 positions, 6 to 10 ms |
| 0-1 1-2 0-2 | Draw | 92,449 positions, 14 to 16 ms | 2,964 positions, 3 ms |
| 0-1 2-3 4-5 | Draw | 102,357 positions, 15 to 16 ms | 2,299 positions, 2 to 3 ms |

## Decision

- **The 6-point table goes.** The computer searches 6 points during play with one folded solver
  that lasts as long as the computer, as on 7 points. Its first 6-point move solves the whole
  game; every later move reads memory.
- **With pebbles on 6 points, the computer uses the folded solver too**, with lines to the end, so
  holding out still works there.
- 4 and 5 points keep the plain solver: a whole game there is 11,793 positions or fewer.

## Consequences

- G-15 removes the table: `SixPointTable`, its generator and Gradle step, its resource, its tests
  and `cli table`, and rewrites the table's section of `docs/engine.md`.
- G-16 moves 6 points with pebbles to the folded solver.
- The computer's moves don't change: the values are the same, so `cli bench dial` gives the same
  numbers.
- The times above are from a desktop JVM. Even on a phone 10 times slower, the first 6-point move
  would take about 0.2 s, inside the 400 to 1,200 ms of thinking on screen. The app task measures
  it on a low-end phone, with the 7-point move (decision 0006). If either is too slow, the search
  starts when the level opens.
- A table stays possible through a new decision: `FoldedSolver.valueEveryPosition` values every
  6-point position in about 60 ms.
