# 0010: Magpie hands over one line a round, two in round 3

**Date:** 2026-12-07 · **Status:** accepted

## Context

Magpie, World 4's boss, hands the player its own lines: a Magpie, announced one turn ahead. Its
trick was two lines a round and three in round 3. A level must be winnable against the boss at
full strength, with the charms the player can own by then ("Settled gaps" in
[start-here](../start-here.md#settled-gaps)). In World 4 the player brings one charm: a Snip or a
Gnome (a Firefly changes nothing with perfect play).

G-17 proved the boss rounds from the empty 6-point board (`cli rounds`, "Measured: the boss
rounds" in [`engine.md`](../engine.md#measured-the-boss-rounds)). Two or three lines a round beat
every hand the player can bring, moving first or second.

`AnnouncedSolver` measured three ways to fix it. The player's result, moving first / second:

| Change | Hand | Rounds 1 and 2 | Round 3 |
| --- | --- | --- | --- |
| A. 1 line a round; in round 3, 2 lines, 4 turns apart | Snip | Loss / win | Loss / loss |
| | Gnome | Win / win | Win / win |
| B. 2 and 3 lines as before, a Magpie gifted each round | Snip and the Magpie | Win / win | Win / loss |
| | Gnome and the Magpie | Win / win | Win / win |
| C. 2 and 3 lines as before, a Snip gifted each round | Two Snips | Win / win | Loss / loss |
| | Gnome and the Snip | Win / win | Win / win |

Spacing the lines further doesn't give the trick more lines than it can use. Magpie gets at most
about 9 turns in a 6-point game, so a third line 4 turns after a second never comes. Lines 5 or
more turns apart come down to a single late line.

## Decision

- **Magpie hands over one of its own lines in rounds 1 and 2, at any turn.**
- **In round 3 it hands over two:** the first on its 4th turn at the earliest, the second at
  least 4 of its turns after the first.
- **The mini-boss (World 4, level 8) is round 1's trick:** one line.
- No charm is gifted. The player brings one charm, as everywhere in Worlds 1 to 4.

## Consequences

- A player who brings the Gnome wins every Magpie round at full strength, moving first or second.
  The charm won from the Gnome Gang is the answer to the next boss, as the Snip is to the Gnome
  Gang.
- A Snip wins rounds 1 and 2 and the mini-boss moving second, as Sim without charms can, but loses
  round 3. Which charm to bring matters.
- With no charm, every round is lost.
- The level checker proves level 8 and level 15's rounds with these scripts.
