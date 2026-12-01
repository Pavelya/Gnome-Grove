# 0005: Bosses hold out when losing

**Date:** 2026-12-01 · **Status:** accepted

## Context

Each turn the computer plays a best move with probability k ("The difficulty dial" in
[start-here](../start-here.md#the-difficulty-dial)). The solver knows whether the computer is
winning or losing, so a best move keeps the best result: a win if one exists, else a draw.

When every line loses, there are two ways to pick a best move:

- **Any safe line.** The computer doesn't try to make the game last. The dial table in start-here
  was measured this way, and the engine plays this way (G-03).
- **Hold out.** The computer picks the line that puts off the loss longest, so the person has the
  most turns in which to slip.

G-03 measured both against the careful beginner, 4,000 games per cell. Where the computer moves
first, and so starts in a losing position:

| k | Beginner wins, any safe line | Beginner wins, holding out |
| --- | --- | --- |
| 75% | 20.4% | 13.6% |
| 90% | 15.0% | 6.5% |
| 100% | 11.0% | 1.7% |

Where the beginner moves first, the two rules differ by about 1 point or less.

Neither rule changes whether a level can be won. A player with a winning strategy wins against
either.

## Decision

- **A level switch, `computer.holdsOut`, off by default.** With it on, a best move in a losing
  position is one of the safe lines that put off the loss longest. Winning and drawing positions
  play as before.
- **On for every world's boss (level 15) and for every level of World 8.** World 8's Sixth Stone
  plays perfectly, so it fights to the last line. Mini-bosses (level 8) and all other levels keep
  the switch off.
- **The dial table in start-here stays as it is.** It describes the computer with the switch off.

## Consequences

- Ordinary levels keep the measured dial, and the k ranges per world in start-here stay valid.
- Bosses are harder than their k alone suggests, most when the boss moves first and k is high. A
  World 1 boss with k up to 20% barely changes, because it plays few best moves.
- The difficulty bench (G-06) measures every boss with the switch on, and the boss's k is tuned
  with it on.
- G-11 adds the switch to the engine, `--hold-out` to `cli bench dial` and `cli play`, and the
  measured table with the switch on to `docs/engine.md`.
