# 0009: A broken mark makes an announced charm fizzle

**Date:** 2026-12-05 · **Status:** accepted

## Context

The computer announces every charm one full turn ahead, with a mark on its target ("Rules for
every charm" in [start-here](../start-here.md#charms)). The player answers on the turn between.
The rules didn't say what happens when that answer makes the marked target illegal: for example
drawing on the path the Gnome Gang was to move a line to, or drawing a line so that the line
Magpie was to hand over would close the player's own triangle.

G-05 measured both readings (`cli tricks`, "Measured: the boss tricks" in
[`engine.md`](../engine.md#measured-the-boss-tricks)). The share of the player's won mid-game
6-point positions where the trick has no answer, with the best charm the player can bring:

| Boss | Player's hand | The charm fizzles | The computer picks another target |
| --- | --- | --- | --- |
| Gnome Gang (World 3) | Snip | 1.0% | 12.9% |
| Magpie (World 4) | Gnome | 1.6% | 25.9% |

Breaking the mark is the player's main answer to these two tricks. If the computer could pick
again, the mark would only warn, and the player could rarely do anything about it.

## Decision

- **If the player's answer makes the marked target illegal, the announced charm fizzles:** it is
  spent, and the computer draws a line instead on that turn.
- This holds for every charm the computer announces, boss tricks or not. Snooze and Twin Spin
  have no target, but a Twin Spin that can no longer be used, because fewer than two free lines
  are left, fizzles the same way.

## Consequences

- With one charm in hand, the player can answer the Gnome Gang's and Magpie's announced tricks in
  all but 1.0% and 1.6% of their won positions.
- G-17 proves whole boss rounds with this rule.
