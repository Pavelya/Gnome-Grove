# 0011: After a Pebble on 7 points, the boss holds out within a time limit

**Date:** 2026-12-07 · **Status:** accepted

## Context

Bosses hold out when losing ([decision 0005](0005-bosses-hold-out-when-losing.md)): they put the
loss off as long as they can. That needs every line's value with lines to the end. With pebbles on
7 points that search takes seconds, so a 7-point level that holds out has no pebbles
([decision 0006](0006-seven-points-solved-and-searched-in-play.md)), and the computer refuses
to hold out with pebbles on 7 points.

But a level's start lines are not the only way pebbles arrive. The player wins the Pebble charm
from World 5's boss and brings it into World 6, whose levels are on 7 points and whose boss holds
out. Used against that boss, the Pebble stops the computer with an error.

`cli bench pebble` measured what a Pebble does there, on an Apple M1 with JDK 21. In 500 games
between the careful beginner and World 6's boss (k = 70%, holding out), the beginner put a pebble
on a random free path on a random one of its turns. Then the boss's next move was timed, each time
with a new solver, as the boss meets its first pebble. Times in ms:

| Lines drawn | Positions | Holding out: median | 90% | Longest | Win or loss only: median | Longest |
| --- | --- | --- | --- | --- | --- | --- |
| 0 to 3 | 124 | 1,642 | 1,951 | 2,292 | 36 | 676 |
| 4 to 7 | 102 | 149 | 768 | 1,326 | 6 | 252 |
| 8 to 11 | 115 | 4 | 13 | 21 | 2 | 10 |
| 12 to 21 | 159 | 2 | 2 | 6 | 2 | 7 |
| All | 500 | 9 | 1,751 | 2,292 | 3 | 676 |

- Holding out took longer than 0.4 s in 28% of positions, longer than 1.2 s in 22%, and never longer
  than 5 s. Every position a Pebble can make with 0 to 2 lines drawn (12, once per renumbering)
  takes 1.0 to 1.9 s. The longest is a pebble on the empty board: 688,561 positions, about 9 to
  19 MB of memory.
- Once the search is done, every later move holding out reads memory: 4 ms at most.
- Win or loss only, later moves search again: 869 ms at most.

After a random pebble the boss was losing in 378 of the 500 positions. From those, 20 games each
against the careful beginner. The beginner's wins:

| Boss's k | Boss holds out | Boss plays win or loss only |
| --- | --- | --- |
| 70% | 56.9% | 64.2% |
| 100% | 47.4% | 59.2% |

Three options were weighed:

1. **Stop holding out once a pebble lands.** Fast, but the boss is weaker for the rest of the
   round: 7 points more wins for the beginner at k = 70%, 12 at k = 100%.
2. **Grey out the Pebble on 7-point levels where the computer holds out.** No cost in time, but
   the charm won from World 5's boss can't be used against World 6's boss, nor in World 8's
   7-point round.
3. **Hold out anyway, with a time limit.** Usually instant, but a pebble in the first 4 lines
   takes 1.6 s typically and up to 2.3 s on a desktop, past the 400 to 1,200 ms of thinking on
   screen. A phone is slower.

## Decision

Options 3 and 1 together:

- **The Pebble charm can be used against a computer that holds out on 7 points.** Nothing is
  greyed out.
- **After a pebble lands mid-game, the computer holds out with a time limit of 1.2 s**, the top of
  the thinking shown on screen. It searches with lines to the end as usual.
- **If the search hasn't finished in time, the computer plays win or loss only for that move**:
  a winning line if one wins, else a drawing line, else any safe line.
- **The search goes on from where it stopped**, keeping what it has valued, and the computer holds
  out again as soon as it finishes. Each new pebble starts a new search under the same rule.
- **A 7-point level that holds out still has no start pebbles** (decision 0006). This decision
  covers only pebbles that arrive during the game.

## Consequences

- From 8 lines drawn on, the search always finished in 21 ms or less, so the boss holds out on
  every move. On the desktop the longest search, 2.3 s, finishes within the boss's second move
  after the pebble, so the boss plays win or loss only for one move at most.
- G-21 builds it: the engine's refusal goes, and the computer gets a search it can stop at a time
  limit and carry on later. The core's background thinking with a time limit runs it in the app.
- The times above are from a desktop JVM. The app task measures them on a low-end phone, where
  more early pebbles will run past the limit. That makes the boss softer for a move or two, never
  stuck.
- Memory can reach about 19 MB for one early pebble on top of the 7-point game, held while the
  round lasts.
- The win-or-loss-only fallback itself took up to 869 ms on a later move, over G-12's 0.5 s target
  for pebbles on 7 points. G-22 looks into it.
