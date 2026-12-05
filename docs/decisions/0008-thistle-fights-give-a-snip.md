# 0008: Thistle's fights give the player a Snip

**Date:** 2026-12-05 · **Status:** accepted

## Context

Thistle, World 1's boss, erases one of its own lines each round: a Snip, announced one turn
ahead. The mini-boss (level 8) is a first meeting with Thistle, its trick at its weakest: one
round, one Snip. A level must be winnable against the boss at full strength, with the charms the player can
own by then ("Settled gaps" in [start-here](../start-here.md#settled-gaps)). In World 1 that is
none: charms are won from bosses, and Thistle is the first.

G-05 measured the trick (`cli tricks`, "Measured: the boss tricks" in
[`engine.md`](../engine.md#measured-the-boss-tricks)), in won mid-game 6-point positions:

| Player's hand | Won positions where the announced Snip has no answer | Round from the empty board, at full strength |
| --- | --- | --- |
| None | 97.5% | Lost moving first and moving second |
| One Snip | 12.0% | Won moving second |

A charm is worth almost a whole game, so a player without one can't answer a boss that has one.

## Decision

- **Every round where Thistle uses its trick starts with one Snip in the player's hand:** the
  mini-boss (World 1, level 8) and each round of the boss fight (level 15). It is set in the
  level's `player.giftedCharms`. A round never starts with more than one.
- **A gifted Snip left over is not kept** after the level. The Snip the player wins by beating
  Thistle is the first one they own.

## Consequences

- Each of these rounds is Snip against Snip, so it can be won at full strength by the player
  moving second, as Sim without charms can.
- The stars rule doesn't change: a win without using the Snip still earns the second star.
- The level checker proves levels 8 and 15 with the Snip in the player's hand.
