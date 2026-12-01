# Three looks

Three candidate looks for Sixth Stone (task X-06). Each gives the paper, the two side inks, the two
pale inks, the fonts and the board frame, in a light and a dark version, with a sample board drawn
in code and its checks. The owner chose **Moss and Ember**
([decision 0003](../decisions/0003-look-moss-and-ember.md)).

None of them is Pinfold's Notebook (red and blue ink on cream, Caveat and Nunito).

## What every look gives

| Colour | Used for |
| --- | --- |
| Paper | The screen background, around the board |
| Board | The round board, a shade lighter than the paper in light and dark |
| Card | Cards, dialogs and sheets that sit on the paper |
| The player's ink | The player's lines, the danger line, the player's name; in pictures, accents such as a boss's crown |
| The computer's ink | The computer's lines, main buttons; in pictures, the gnome and every boss |
| Two pale inks | Hatching inside a closed triangle, in its owner's pale ink; shading in pictures |
| Pencil | Text, icons, the points and their rune marks |
| Graphite | Secondary text, the board frame's quiet parts |

The player's ink is always the lighter, warmer one, and the computer's ink the darker forest
colour. That keeps the two sides apart in lightness, not only in hue (see [Checks](#checks)).

**The sample** shows the same moment in every look, at 1 px per dp: a 6-point board where the
computer has just closed triangle 1-2-4 (hatched in its pale ink, cracked and scribbled over in its
ink), three player lines, and the danger line 0-5 (dashed in the player's ink), which would close
the player's triangle 0-3-5. Lines sag slightly, like thread. The computer's round picture sits
above the board and the player's place below it, like a duel. The face and the spool are stand-ins
drawn in code; the real pictures come from [`illustrations.md`](illustrations.md). Under each
board, the swatches in the order of the colour table: paper, board, card, player's ink, computer's
ink, player's pale, computer's pale, Pencil, Graphite.

## 1. Moss and Ember

Warm kraft paper, the forest's deep moss green against a glowing ember orange. Earthy and autumnal,
a sketchbook by the fire.

<img src="looks/moss-ember.svg" alt="Moss and Ember, light and dark: a round paper board on kraft, moss-green computer lines with a hatched, scribbled triangle, ember-orange player lines and a dashed ember danger line" width="720">

| Name | Light | Dark |
| --- | --- | --- |
| Paper (warm kraft) | `#EDE1C8` | `#1D1914` |
| Board | `#F5ECDA` | `#241F18` |
| Card | `#FBF6EA` | `#29241D` |
| Ember (player) | `#9E470A` | `#FFC680` |
| Moss (computer) | `#182C13` | `#6A9A4C` |
| Ember pale | `#E3B693` | `#4C301E` |
| Moss pale | `#B9C49F` | `#2B3B1F` |
| Pencil | `#2B2620` | `#EFE6D6` |
| Graphite | `#5C5246` | `#ADA190` |

**Fonts.** [Fraunces](https://fonts.google.com/specimen/Fraunces) for headings: a soft old-style
serif with a slight wobble, storybook but grown-up. [Figtree](https://fonts.google.com/specimen/Figtree)
for everything else: plain, friendly and clear at small sizes.

**Board frame.** A paper disc a shade lighter than the kraft, its edge drawn once in Pencil with a
dotted guide just inside, like a circle cut out and laid on the page.

## 2. Pine and Amber

Pale birch paper, dark pine green against warm amber. Cool and crisp, daylight in a pine wood.

<img src="looks/pine-amber.svg" alt="Pine and Amber, light and dark: a board held in an embroidery hoop on pale birch paper, dark pine computer lines and amber player lines" width="720">

| Name | Light | Dark |
| --- | --- | --- |
| Paper (birch) | `#EEF0EA` | `#151A19` |
| Board | `#F7F8F4` | `#1B2120` |
| Card | `#FFFFFF` | `#1F2625` |
| Amber (player) | `#A15800` | `#FFC874` |
| Pine (computer) | `#0E3431` | `#4D9C92` |
| Amber pale | `#E8C899` | `#523C1E` |
| Pine pale | `#B2CEC8` | `#1E4641` |
| Pencil | `#232826` | `#E7ECEA` |
| Graphite | `#535C58` | `#9DA8A4` |

**Fonts.** [Shantell Sans](https://fonts.google.com/specimen/Shantell+Sans) for headings: neat
marker handwriting. [Atkinson Hyperlegible Next](https://fonts.google.com/specimen/Atkinson+Hyperlegible+Next)
for everything else: drawn so that similar letters and digits can't be confused.

**Board frame.** An embroidery hoop: a wide Graphite ring between two thin Pencil edges. The lines
are threads stitched across it.

## 3. Bramble and Fern

Oat linen paper, deep bramble purple against fresh fern green. Soft and a little magical, dusk at
the edge of the wood.

<img src="looks/bramble-fern.svg" alt="Bramble and Fern, light and dark: a board edged with running stitches on oat linen, bramble-purple computer lines and fern-green player lines" width="720">

| Name | Light | Dark |
| --- | --- | --- |
| Paper (oat linen) | `#EAE5DB` | `#1B181D` |
| Board | `#F4F0E9` | `#211D24` |
| Card | `#FBF9F5` | `#252128` |
| Fern (player) | `#36741F` | `#ADE38E` |
| Bramble (computer) | `#3A1A4E` | `#AE86CA` |
| Fern pale | `#B3CEA0` | `#2E4125` |
| Bramble pale | `#D2BFDE` | `#463358` |
| Pencil | `#29252A` | `#ECE6EE` |
| Graphite | `#5A5459` | `#A69DA9` |

**Fonts.** [Alegreya](https://fonts.google.com/specimen/Alegreya) for headings: a calligraphic
book serif, like an old storybook. [Alegreya Sans](https://fonts.google.com/specimen/Alegreya+Sans)
for everything else, its matching sans.

**Board frame.** A ring of running stitches in Graphite round the board, with no solid edge, so
the board sits softly in the linen.

## Fonts

All six fonts are on Google Fonts under the SIL Open Font License, which allows use in a commercial
app (checked in each font file's licence field). The body fonts draw all ten digits at one width
only when asked: the app turns on the font feature `tnum` (in Compose,
`fontFeatureSettings = "tnum"`) for scores and counters, so a number counting up doesn't jump about.
Fraunces has no such digits, so in look 1, as Caveat in Pinfold, the heading font never shows
numbers.

| Look | Headings | Body | Body digits, with `tnum` |
| --- | --- | --- | --- |
| Moss and Ember | Fraunces (variable, 100 to 900) | Figtree (variable, 300 to 900) | one width |
| Pine and Amber | Shantell Sans (variable, 300 to 800) | Atkinson Hyperlegible Next (variable, 200 to 800) | one width |
| Bramble and Fern | Alegreya (variable, 400 to 900) | Alegreya Sans (seven weights, 100 to 900) | one width |

## Checks

### Contrast

Ratios use the WCAG 2 formula, cut (not rounded) to two decimals, as the
[WebAIM Contrast Checker](https://webaim.org/resources/contrastchecker/) shows them. Targets: text
at least 4.5:1; lines, points and marks at least 3:1. Every side ink is held to the text target on
paper and on card, because the player's name and score are written in it. The rows marked
"hatching" are a line crossing a hatch line inside a closed triangle. "Quiet" pairs are meant to be
low and have no target.

### Keeping the sides apart

The two side inks are compared as seen, in greyscale, and as seen with each of the three common
types of colour blindness: protanopia (no red cones), deuteranopia (no green cones) and tritanopia
(no blue cones). The simulations use the matrices of Machado, Oliveira and Fernandes (2009) at full
strength, in linear RGB, as on Pinfold's [Piece shapes](https://github.com/Pavelya/dots/blob/main/docs/design/pieces.md#colour-blindness-check)
page. Two numbers per view:

- **Lightness ratio:** the WCAG contrast between the two inks. Target at least 1.8 in every view,
  so the two sides never turn into the same grey. (Pinfold's red and blue: 1.46 and 1.43.)
- **ΔE2000:** the CIEDE2000 colour difference, which counts lightness and hue. Target at least 15
  in every view. Below about 2 most people see no difference.

Moss and Ember is the risky one: red and green are exactly the pair that protanopia and
deuteranopia merge. It passes because the moss is very dark and the ember is pushed towards
orange, so the sides differ in lightness even when their hue is gone.

Each check image shows the sample as seen, in greyscale, and with protanopia, deuteranopia and
tritanopia, light above and dark below.

### Moss and Ember

<img src="looks/moss-ember-check.svg" alt="Moss and Ember as seen, in greyscale, and with protanopia, deuteranopia and tritanopia; light above, dark below" width="720">

| Kind | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Text | Pencil on paper | 4.5 | 11.56 | 14.11 |
| Text | Pencil on card | 4.5 | 13.90 | 12.43 |
| Text | Graphite on paper | 4.5 | 5.89 | 6.88 |
| Text | Graphite on card | 4.5 | 7.07 | 6.06 |
| Text | Ember on paper | 4.5 | 4.82 | 11.35 |
| Text | Moss on paper | 4.5 | 11.50 | 5.27 |
| Text | Ember on card | 4.5 | 5.79 | 9.99 |
| Text | Moss on card | 4.5 | 13.82 | 4.64 |
| Text | Paper on Moss (main button) | 4.5 | 11.50 | 5.27 |
| Line | Ember on board | 3 | 5.32 | 10.62 |
| Line | Moss on board | 3 | 12.70 | 4.93 |
| Line | Ember on Moss pale (hatching) | 3 | 3.41 | 7.80 |
| Line | Moss on Moss pale (hatching) | 3 | 8.13 | 3.62 |
| Line | Ember on Ember pale (hatching) | 3 | 3.38 | 7.80 |
| Line | Moss on Ember pale (hatching) | 3 | 8.07 | 3.62 |
| Point | Pencil on board | 3 | 12.77 | 13.20 |
| Point | Pencil on paper | 3 | 11.56 | 14.11 |
| Quiet | Board on paper | – | 1.10 | 1.06 |
| Quiet | Ember pale on board | – | 1.57 | 1.36 |
| Quiet | Moss pale on board | – | 1.56 | 1.36 |

The two side inks:

| View | Light: lightness ratio | Light: ΔE2000 | Dark: lightness ratio | Dark: ΔE2000 |
| --- | --- | --- | --- | --- |
| Seen | 2.38 | 40 | 2.15 | 34 |
| Greyscale | 2.37 | 19 | 2.15 | 19 |
| Protanopia | 1.94 | 19 | 1.91 | 16 |
| Deuteranopia | 2.69 | 27 | 2.31 | 21 |
| Tritanopia | 2.35 | 43 | 2.03 | 44 |

Every pair with a target meets it. The two inks stay apart in every view.

### Pine and Amber

<img src="looks/pine-amber-check.svg" alt="Pine and Amber as seen, in greyscale, and with protanopia, deuteranopia and tritanopia; light above, dark below" width="720">

| Kind | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Text | Pencil on paper | 4.5 | 13.03 | 14.73 |
| Text | Pencil on card | 4.5 | 14.96 | 12.90 |
| Text | Graphite on paper | 4.5 | 6.01 | 7.18 |
| Text | Graphite on card | 4.5 | 6.90 | 6.29 |
| Text | Amber on paper | 4.5 | 4.67 | 11.53 |
| Text | Pine on paper | 4.5 | 11.76 | 5.43 |
| Text | Amber on card | 4.5 | 5.36 | 10.10 |
| Text | Pine on card | 4.5 | 13.51 | 4.76 |
| Text | Paper on Pine (main button) | 4.5 | 11.76 | 5.43 |
| Line | Amber on board | 3 | 5.03 | 10.71 |
| Line | Pine on board | 3 | 12.66 | 5.04 |
| Line | Amber on Pine pale (hatching) | 3 | 3.21 | 6.85 |
| Line | Pine on Pine pale (hatching) | 3 | 8.07 | 3.23 |
| Line | Amber on Amber pale (hatching) | 3 | 3.36 | 6.80 |
| Line | Pine on Amber pale (hatching) | 3 | 8.46 | 3.20 |
| Point | Pencil on board | 3 | 14.03 | 13.68 |
| Point | Pencil on paper | 3 | 13.03 | 14.73 |
| Quiet | Board on paper | – | 1.07 | 1.07 |
| Quiet | Amber pale on board | – | 1.49 | 1.57 |
| Quiet | Pine pale on board | – | 1.56 | 1.56 |

The two side inks:

| View | Light: lightness ratio | Light: ΔE2000 | Dark: lightness ratio | Dark: ΔE2000 |
| --- | --- | --- | --- | --- |
| Seen | 2.51 | 41 | 2.12 | 39 |
| Greyscale | 2.51 | 20 | 2.11 | 19 |
| Protanopia | 2.06 | 28 | 1.80 | 26 |
| Deuteranopia | 2.81 | 37 | 2.35 | 37 |
| Tritanopia | 2.48 | 47 | 1.98 | 48 |

Every pair with a target meets it. The two inks stay apart in every view.

### Bramble and Fern

<img src="looks/bramble-fern-check.svg" alt="Bramble and Fern as seen, in greyscale, and with protanopia, deuteranopia and tritanopia; light above, dark below" width="720">

| Kind | Pair | Target | Light | Dark |
| --- | --- | --- | --- | --- |
| Text | Pencil on paper | 4.5 | 12.01 | 14.32 |
| Text | Pencil on card | 4.5 | 14.34 | 12.90 |
| Text | Graphite on paper | 4.5 | 5.87 | 6.70 |
| Text | Graphite on card | 4.5 | 7.01 | 6.04 |
| Text | Fern on paper | 4.5 | 4.55 | 11.84 |
| Text | Bramble on paper | 4.5 | 11.63 | 5.91 |
| Text | Fern on card | 4.5 | 5.43 | 10.66 |
| Text | Bramble on card | 4.5 | 13.89 | 5.32 |
| Text | Paper on Bramble (main button) | 4.5 | 11.63 | 5.91 |
| Line | Fern on board | 3 | 5.03 | 11.18 |
| Line | Bramble on board | 3 | 12.85 | 5.57 |
| Line | Fern on Bramble pale (hatching) | 3 | 3.33 | 7.54 |
| Line | Bramble on Bramble pale (hatching) | 3 | 8.51 | 3.76 |
| Line | Fern on Fern pale (hatching) | 3 | 3.33 | 7.45 |
| Line | Bramble on Fern pale (hatching) | 3 | 8.52 | 3.71 |
| Point | Pencil on board | 3 | 13.27 | 13.52 |
| Point | Pencil on paper | 3 | 12.01 | 14.32 |
| Quiet | Board on paper | – | 1.10 | 1.05 |
| Quiet | Fern pale on board | – | 1.50 | 1.50 |
| Quiet | Bramble pale on board | – | 1.50 | 1.48 |

The two side inks:

| View | Light: lightness ratio | Light: ΔE2000 | Dark: lightness ratio | Dark: ΔE2000 |
| --- | --- | --- | --- | --- |
| Seen | 2.55 | 64 | 2.00 | 63 |
| Greyscale | 2.53 | 21 | 1.99 | 17 |
| Protanopia | 2.73 | 50 | 2.09 | 48 |
| Deuteranopia | 2.43 | 44 | 1.93 | 43 |
| Tritanopia | 2.48 | 42 | 1.95 | 38 |

Every pair with a target meets it. The two inks stay apart in every view.

### Redrawing

[`looks/draw.py`](looks/draw.py) draws every sample and check image from the values on this page
and prints the tables. Run `python3 docs/design/looks/draw.py` from the repository root; it needs
only Python 3. Every colour on the board is solid, so a colour-blind view is the same drawing with
each colour passed through the simulation.
