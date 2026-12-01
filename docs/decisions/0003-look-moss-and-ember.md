# 0003: The look is Moss and Ember

**Date:** 2026-12-01 · **Status:** accepted

## Context

Sixth Stone needs its own look, so it never reads as Pinfold with a new board: its own paper, side
inks, pale inks, fonts and board frame. Task X-06 drafted three looks, each with a sample board
drawn in code, a contrast check and a colour-blindness check
([`docs/design/looks.md`](../design/looks.md)):

- **Moss and Ember**: warm kraft paper, deep moss green against ember orange.
- **Pine and Amber**: pale birch paper, dark pine against amber.
- **Bramble and Fern**: oat linen paper, bramble purple against fern green.

All three pass every check. The owner chose Moss and Ember: the kraft paper looks least like
Pinfold's cream notebook, and the earthy colours suit the forest.

## Decision

**Colours.** Every colour is solid. The player draws in Ember, the computer in Moss. Two players on
one phone use the same two inks.

| Name | Light | Dark | Used for |
| --- | --- | --- | --- |
| Paper | `#EDE1C8` | `#1D1914` | The screen background, around the board; the map pages |
| Board | `#F5ECDA` | `#241F18` | The round board |
| Card | `#FBF6EA` | `#29241D` | Cards, dialogs and sheets that sit on the paper |
| Ember | `#9E470A` | `#FFC680` | The player's lines, the danger line, the player's name and score |
| Moss | `#182C13` | `#6A9A4C` | The computer's lines, its name and score; main buttons |
| Ember pale | `#E3B693` | `#4C301E` | Hatching in the player's closed triangle; shading in pictures |
| Moss pale | `#B9C49F` | `#2B3B1F` | Hatching in the computer's closed triangle; shading in pictures |
| Pencil | `#2B2620` | `#EFE6D6` | Text, icons, the points and their rune marks |
| Graphite | `#5C5246` | `#ADA190` | Secondary text; the board's dotted guide |

**Fonts.** Both are on Google Fonts under the SIL Open Font License.

| Font | Use |
| --- | --- |
| [Fraunces](https://fonts.google.com/specimen/Fraunces) (variable, 100 to 900) | Headings only, never numbers: it has no digits of one width |
| [Figtree](https://fonts.google.com/specimen/Figtree) (variable, 300 to 900) | Everything else. Scores, counters and move numbers turn on the font feature `tnum`, so all ten digits share one width |

**Board frame.** The round board is a paper disc in the Board colour, a shade lighter than the
kraft, its edge drawn once in Pencil with a dotted Graphite guide just inside, like a circle cut
out and laid on the page. The computer's picture (the gnome or the boss) sits above the board, and
the player's place below it, so they face each other across it like a duel.

**Pictures** use the four light inks: Moss, Ember, Moss pale and Ember pale, plus white for the
whites of eyes and teeth. The computer, the gnome and every boss are drawn in Moss; Ember is for
accents, such as a boss's crown. The core's picture script makes the dark versions.

## Consequences

- **Checks.** Every pair with a target meets it: text at least 4.5:1, lines and marks at least
  3:1, in light and dark. The two side inks stay at least 1.91:1 apart in lightness and ΔE2000 16
  apart in colour as seen, in greyscale and with protanopia, deuteranopia and tritanopia
  (`looks.md`, Checks). Pinfold's red and blue reach 1.46:1.
- **Red and green rely on lightness.** Protanopia and deuteranopia merge red and green, so the sides
  stay apart only because Moss is much darker than Ember. Any change to either ink must keep the
  targets in `looks.md`; `docs/design/looks/draw.py` checks them.
- **Moss is nearly black on light paper.** In pictures the gnome and the bosses read as dark ink,
  with their colour in the Moss pale shading.
- **The prompts** in `docs/design/illustrations.md` name these inks, so pictures can be generated.
- **D-01** builds the board, pieces and screens on this look; D-05 drafts the points as rune
  stones. The full theme page (sizes, drawing order, Material roles) is D-01's.
- **The core** must let a game set its own fonts and its round board frame through the look object
  asked of G-30 (`docs/drafts/pinfold-g-30.md`).
- Changing the look later means a new decision record, and every prompt changes with it.
