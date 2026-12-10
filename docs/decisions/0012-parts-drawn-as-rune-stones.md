# 0012: The parts around the board are drawn as rune stones

**Date:** 2026-12-10 · **Status:** accepted

## Context

D-01's first level card used each part's plain app form: a rounded sheet with a drag handle, a
list of rows, stars as a bulleted list, a flat pill button. The owner found it read as an app, not
a game, and asked for a game's feel without losing clear navigation, and without looking like
Pinfold.

The series shares where each part of a screen sits and how screens flow, so a Pinfold player finds
their way. Each game owns how its parts are drawn. A screen reads as a game when its parts are
objects of the game's world, its goals are shown as things to win, and its buttons have depth and
press down. D-01 drew two directions on the canvas, both ink on paper, the series' medium:

- **A. Rune stones:** buttons, frames and goals are stones drawn in ink, with a hatched foot.
- **B. Thread and tags:** cards are kraft tags on thread, buttons are patches sewn on, the
  world's name is on a ribbon.

The owner chose A: it is closer to the paper game being built.

## Decision

The parts around the board are drawn as rune stones, in the inks of
[decision 0003](0003-look-moss-and-ember.md):

- **Buttons** are flat stone slabs with a hand-drawn Pencil edge, standing on a foot hatched in
  Graphite. A pressed button sinks onto its foot.
- **Small icon buttons** (Pause, Close) are small standing stones with the icon carved in.
- **Cards and sheets** are stone slabs with a dotted guide inside the edge, like the board.
- **Goals** (stars, a boss's rounds, the computer's strength) are small standing stones, filled
  in their ink once won.
- **The opponent's picture** sits in a hand-drawn stone ring.

Each part keeps its words, its place and touch targets of at least 48 dp. The sizes are on
[`docs/design/board.md`](../design/board.md).

## Consequences

- Sixth Stone shares Pinfold's layout but none of its notebook parts (tape, sticky notes, ruled
  paper).
- **The core** must let a game draw its own main button and its pressed state, cards and sheets,
  headings, star marks, small icon buttons and a booster's count, through the look object. Today
  the look object holds only paper, inks, fonts, the board frame and the opponent's place. This
  gap goes to Pinfold's F-19.
- Every later screen (map, result, settings, shop) is drawn in the same stones.
- B stays on the canvas as the direction not chosen.
