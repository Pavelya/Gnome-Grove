# 0006: 7 points is solved, and the computer searches it during play

**Date:** 2026-12-01 · **Status:** accepted

## Context

On 6 points the computer reads its values from a table built with the engine
([`engine.md`](../engine.md#the-6-point-table)). Nobody had solved 7 points, so the computer drew
random safe lines there. G-04 asked whether a full 7-point solve is possible, and if not, whether
a depth-limited search scored by safe lines should play instead.

**Folding.** Numbering the points differently doesn't change how a position plays. A 7-point
position has 5,040 renumberings. The engine's `FoldedSolver` keeps one place in memory for all of
them. On 6 points it folds every position into exactly the 6,617 entries of the 6-point table, and
unfolding its counts gives back start-here's 1,350,022 reachable positions.

**What was tried.** On an Apple M1 with 8 GB and JDK 21:

| Search | Result | Positions | Time | Memory |
| --- | --- | --- | --- | --- |
| start-here's Python reference solver, as written | Second player wins | 10,355,867 | 72.8 s | About 1 GB |
| The same search in Kotlin (`OutcomeSearch`) | Second player wins | 10,355,867 | 2.5 s | About 140 MB |
| Full search with lines to the end, not folded (`Solver`) | Didn't finish | 359,421,531 needed | Stopped after 14 minutes | Ran out: the machine was swapping 10.5 GB |
| Win or loss only, folded | Second player wins | 24,242 | 0.04 s | Under 1 MB |
| Full search with lines to the end, folded | Loss in 19 for the first player | 77,608 | 0.24 to 0.37 s | About 2 MB |

So 7-point Sim is a second-player win. With perfect play the first player loses on the 19th line
of 21. 359,421,531 positions can be reached when both players avoid closing their own triangle.

**Table or search.** From `cli table 7`:

| | Search during play | A table, as on 6 points |
| --- | --- | --- |
| The computer's first move | About 0.29 s: it solves the whole game | A lookup |
| Every later move | Under 0.2 ms, from memory | 8 µs a lookup |
| App size | Nothing | 1.7 MB (243,895 positions), against 33 KB for 6 points |
| Build | Nothing | About 3 s more on every engine build |
| Pebbles | Covered | Not covered |

**Pebbles.** Pebbles break the symmetry, so folding saves less. With 1 to 4 pebbles (8 layouts,
`cli solve 7 --pebbles`), every layout is still a second-player win. The full search takes 0.8 to
8.6 s and up to 2.4 million positions. Win or loss only takes 0.01 to 0.36 s.

## Decision

- **7 points is solved.** The result goes into start-here's measured facts. No depth-limited
  search is needed.
- **The computer searches 7 points during play, with the folded solver.** No 7-point table. One
  solver lasts the whole app session: the first 7-point move solves the whole game, and every move
  after that reads memory. It covers start lines and the positions charms make.
- **With pebbles on 7 points, the computer uses win or loss only.** That is all a best move needs
  unless the computer holds out.
- **A 7-point level that holds out (decision 0005) has no pebbles.** Holding out needs lines to the
  end, which take seconds to search with pebbles.

## Consequences

- G-12 wires the folded solver into the computer on 7 points. Until then it draws random safe
  lines there.
- G-06's level checker refuses a 7-point level with `computer.holdsOut` and pebbles.
- The times above are from a desktop JVM. When the app task brings the computer to the phone, it
  measures the first 7-point move on a low-end phone. If that move takes longer than the 400 to
  1,200 ms of thinking on screen, the search starts when the level opens. A table stays possible
  through a new decision: `FoldedSolver.valueEveryPosition` already values every position.
- Nothing changes at launch: worlds 1 to 4 have no 7-point levels.
- A perfect computer is now possible on 7 points, so the solver no longer limits X-03 (7 points
  earlier than World 6).
- The folded search does 6 points in 0.02 s with 2,250 positions. G-13 decides whether the
  6-point table is still needed.
