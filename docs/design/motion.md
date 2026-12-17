# Motion

How everything on Sixth Stone's game screen moves: what moves, in which order, for how long,
which sound and vibration start when, and what shows when the phone's animations are removed.
A-01 (the board view) and the app tasks after it build these moments as written here.

Every time is in milliseconds (ms), counted from the moment's 0, which each section names. Sizes
and colours are those of [`board.md`](board.md); the still frames on the
[Sixth Stone canvas](https://claude.ai/artifact/HbQgPG4MLBjmnZMeq9dx11) are where these moments
end. Sound names are those of [`sound.md`](sound.md).

Each moment has a GIF, light and dark, drawn from the times on this page with D-01's board and
screen. The signature moments also have a strip of key frames. A dark band above each GIF frame
names the step, the sound or vibration that starts, and the time since the step began. The band
and the grey fingertip belong to the mock-up, not the game. The gnome and the Gnome Gang are
stand-ins drawn in code, as on the canvas.

## Rules for all motion

These are the series' motion rules, which the core gives every game (Pinfold's
[`docs/design/motion.md`](https://github.com/Pavelya/dots/blob/main/docs/design/motion.md)), as
they apply to Sim.

1. **The board never waits.** It takes every tap at once. A tap during a moment finishes it
   (everything jumps to its end state), and the tap still counts: it can pick a stone. No moment
   holds the next tap back.
2. **The computer waits for the player.** The computer thinks for 400 to 1,200 ms on screen
   ([start-here](../start-here.md#the-difficulty-dial)), counted from 0 of the player's line. Its
   line never starts before 600 ms, when the player's thread has settled, so the player sees
   their own move land first.
3. **The board stays solid.** On the board, things are spun like thread, grow, shrink, move or
   blend from one ink to another. Nothing on the board turns see-through. Notes and cards may
   fade and slide.
4. **Movement stops on its own.** Nothing moves for longer than 5 seconds. The danger pulse stops
   after three beats.
5. **With animations removed** (Android's **Remove animations** setting), every moment shows its
   end state at once. The information stays: the danger lines, the marks, the counts, the stars.
   Sounds and vibrations still come, at the moment's 0.
6. **Touch.** A light vibration when a line lands, a strong one when a triangle closes, and the
   others named below. The computer's lines are felt too. The vibration setting turns them off,
   and so does the phone's own touch feedback. A sound starts with its vibration.

**Easing**, as on the series' page:

| Name on this page | What it does | In Compose |
| --- | --- | --- |
| ease out | starts fast, settles gently; things arriving | `LinearOutSlowInEasing` |
| ease in | starts gently, leaves fast; things leaving | `FastOutLinearInEasing` |
| ease in-out | gentle at both ends; things moving across | `FastOutSlowInEasing` |
| linear | the same speed throughout; carving, scribbling, writing | `LinearEasing` |

Times are exact, so the build uses timed animations (`tween` and `keyframes`), not springs.

## Timing table

| Moment | Starts when (its 0) | Length | Sound, at | Vibration, at | With animations removed |
| --- | --- | --- | --- | --- | --- |
| [A line spun like thread](#a-line-spun-like-thread) | the line is picked: the finger lifts on the second stone, or the second tap | 600 ms | `sfx_line_1` to `_3`, 0 | light, 0 | the line at rest at once |
| [The computer's line](#a-line-spun-like-thread) | 600 to 1,200 ms after the player's line | 600 ms | `sfx_line` at 85% speed, 0 | light, 0 | the line at rest at once |
| [A closed triangle](#a-closed-triangle-cracks) | the closing line is picked | 1,100 ms | the line's, 0; `sfx_scribble`, 600 | strong, 220 | the closed triangle at once; `sfx_scribble` and the strong vibration at 0 |
| [The sixth stone wakes](#the-sixth-stone-wakes) | lesson 4's board shows; in World 8's boss fight, before rounds 2 and 3 | 2,400 ms | `sfx_wake`, 500 (its chime at 1,300) | light, 500; medium, 1,300 | the new board and the note at once |
| [Danger lines](#danger-lines) | the player's turn begins with a danger line that wasn't there on their last turn | 4,750 ms, then still | `sfx_danger`, 0 | none | the dashed lines at once, still |
| [Snip](#charms) | Confirm | 480 ms | `sfx_snip`, 0 | light, 0 | the line gone at once |
| [Firefly](#charms) | Confirm | 500 ms | `sfx_firefly`, 0 | light, 0 | the marks at once |
| [Gnome](#charms) | Confirm | 700 ms | `sfx_gnome`, 320 | light, 400 | the line on its new path at once |
| [Magpie](#charms) | Confirm | 450 ms | `sfx_magpie`, 0 | light, 0 | the line in its new ink at once |
| [A boss announces its trick](#a-bosss-announced-trick) | the boss's line has settled | 450 ms, then still | `sfx_boss_turn`, 0 | none | the mark and the note at once |
| [The trick](#a-bosss-announced-trick) | the boss's thinking time ends, on its next turn | as its charm | as its charm | as its charm | as its charm |
| [The trick fizzles](#a-bosss-announced-trick) | the same, when the mark is broken | 250 ms, then the boss's line at 600 | none | none | the mark gone and the note at once |
| [End of a game](#end-of-a-game) | the closed triangle has played out, or a draw's last line has settled | 1,800 ms to the last star | `sfx_win`, `sfx_lose` or `sfx_draw`, 300; `sfx_star` as each star lands | light, as each star lands | the card and its stars at once |
| [The turn mark](#small-moves) | a line or a charm is picked | 200 ms | none | none | the mark under the new side at once |
| [A slab pressed](#small-moves) | the finger goes down on a button | 50 ms down, 120 ms up | none | none | the same: a press is a state, not a decoration |
| [A face changes](#faces) | the moment that changes it | 300 ms | none | none | the new face at once |

"A tap" finishes every moment above, and the tap still counts (rule 1). The longest wait for a
tap is 0 ms.

## The signature moments

The three moments Sixth Stone owns ([start-here](../start-here.md#shared-with-the-series-owned-by-sixth-stone)).
Each has a strip of key frames on the board and a GIF of the whole screen.

### A line spun like thread

The player picks a line by dragging from one stone to another, or by tapping two stones. While
the finger is down, a thin straight Graphite line runs from the stone to the finger
([`board.md`](board.md#the-pieces)); it follows the finger at once and makes no sound. 0 ms is the
moment the line is picked: the finger lifts on the second stone, or the second stone is tapped.

<img src="motion/strip-line.png" width="720" alt="Key frames on the board: the player's Ember line from the lower left stone spinning out straight to the lower right stone, reaching it at 220 ms, sagging below its rest at 400 ms and settling to its slight sag at 600 ms">

<img src="motion/line-light.gif" width="360" alt="Animation: the player drags from a stone to another and lifts; the Ember thread spins out, sags and settles; the gnome thinks, then its Moss thread spins out the same way">

[Same in the dark version](motion/line-dark.gif)

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | The dragged Graphite line goes. Any danger lines go. The free-line count drops by one. `sfx_line` and a light vibration. | |
| 0 to 220 | The thread is spun out from the first stone to the second, taut and straight, in the side's ink. | ease out |
| 0 to 200 | The turn mark moves to the other side ([Small moves](#small-moves)). | ease out |
| 220 to 340 | The stone it reaches nods: it grows to 106% and back, as if it caught the thread. | ease out, then ease in-out |
| 220 to 400 | The thread sags past its rest, to 5% of its length. | ease out |
| 400 to 600 | It settles to its rest, 3.5% of its length. | ease in-out |

- **The computer's line** plays the same way, at 0 of its own line, with `sfx_line` at 85% speed.
- **Two players** spin their lines the same way; Moss lines play `sfx_line` at 85% speed.
- **A fogged line** (Bog Wisp's) spins out the same way as its two thin Graphite strokes, and
  `sfx_fog` plays in place of `sfx_line`.
- **The three takes** of `sfx_line` are played in turn, at 95% to 105% speed ([`sound.md`](sound.md),
  rule 5).

### A closed triangle cracks

A line that closes a triangle in its owner's ink ends the game. The triangle cracks, is hatched in
its owner's pale ink, then is scribbled over, like a crossed-out sum. 0 ms is the moment the
closing line is picked.

<img src="motion/strip-closed.png" width="720" alt="Key frames on the board: the gnome's closing Moss line reaches its stone; a jagged pencil crack runs across the triangle; the hatching spreads from the corner while the crack turns to the board's colour; the Moss scribble is drawn row by row; the triangle ends hatched, scribbled and cracked">

<img src="motion/closed-light.gif" width="360" alt="Animation: the gnome's line closes its triangle; the board shakes, the triangle cracks, is hatched and scribbled over, and the gnome turns upset">

[Same in the dark version](motion/closed-dark.gif)

| Time | What moves | Easing |
| --- | --- | --- |
| 0 to 600 | The closing line spins out as any line, with its sound and light vibration. | as a line |
| 220 | The thread reaches its stone: the triangle is closed. Strong vibration. | |
| 220 to 370 | The board shakes sideways: 2 dp, two swings, each smaller. | |
| 220 to 420 | The crack runs in Pencil from the corner the thread reached to the middle of the far side, in its 7 jagged steps. | linear |
| 400 to 700 | The hatching spreads across the triangle from that corner, in the owner's pale ink. | linear |
| 420 to 700 | The crack blends from Pencil to the Board colour, so it stays as a gap through the hatching and the scribble. | ease in-out |
| 600 to 1,100 | The scribble is drawn row by row, top to bottom, in the owner's ink. `sfx_scribble` at 600: at 85% speed, lower, when it is the player's own triangle. | linear |
| 1,100 | The opponent's face changes: upset when it closed the triangle, happy when the player did ([Faces](#faces)). The note says what happened. [End of a game](#end-of-a-game) starts. | |

The crack is drawn first in Pencil because a crack in the Board colour can't be seen on the bare
board: it shows only once the hatching is behind it. Its end state is D-01's frame.

### The sixth stone wakes

The moment the game is named for. A sixth stone rises among five, its rune is carved, and it
wakes. It plays twice:

- **In the tutorial,** when lesson 4 opens ([The first five minutes](../start-here.md#the-first-five-minutes)):
  lesson 3's five stones make room, the sixth wakes, and the note says "Now someone always closes
  a triangle."
- **In World 8's boss fight,** the Sixth Stone plays one round on each board size, 5, 6 and 7
  points ([Worlds](../start-here.md#worlds)). Before round 2 the sixth stone wakes the same way,
  and before round 3 the seventh. There, the boss's picture across the board wakes with it, at
  1,300 ms, showing its trick face. World 8 comes after launch; its pictures with it.

0 ms is the moment the board shows with five empty stones (in World 8, when round 1's board has
cleared).

<img src="motion/strip-wake.png" width="720" alt="Key frames on the board: five stones; they walk round the circle, and dust flies where a sixth will stand; the sixth stone rises out of the board; its rune is carved; it wakes with an Ember ring and an Ember rune; the other runes answer one by one; six stones at rest">

<img src="motion/wake-light.gif" width="360" alt="Animation: in lesson 4, the five stones walk round to make room, a sixth stone rises, its rune is carved, it wakes with an Ember ring, the other runes answer in turn, and the note appears">

[Same in the dark version](motion/wake-dark.gif)

| Time | What moves | Easing |
| --- | --- | --- |
| 0 to 600 | The five stones walk round the circle to their places on six points. Stone 0 stays at the top; the others move along the circle, never across it. | ease in-out |
| 400 to 700 | Dust: six small Graphite specks are thrown out where the sixth stone will stand. | ease out |
| 700 to 900 | The specks shrink away. | ease in |
| 500 | `sfx_wake` starts with its knock. Light vibration. | |
| 500 to 800 | The sixth stone rises out of the board from its foot, to 108% of its height. | ease out |
| 800 to 900 | It settles to its size. | ease in-out |
| 900 to 1,300 | Its rune is carved, top to bottom, in Pencil. | linear |
| 1,300 | It wakes: `sfx_wake`'s chime. Medium vibration. The gnome turns surprised. | |
| 1,300 to 1,450 | Its rune blends from Pencil to Ember. | ease out |
| 1,300 to 1,900 | An Ember ring breathes out from it, from 24 to 72 dp across, its line thinning from 2 to 0.5 dp, then gone. | ease out |
| 1,450 to 1,970 | The other runes answer, clockwise from the new stone: each blends to Ember and back in 200 ms, 80 ms apart. They are silent. | ease in-out |
| 1,750 to 1,900 | The new rune blends back to Pencil. | ease in-out |
| 2,100 to 2,400 | The note slides up: "Now someone always closes a triangle." The player's turn begins. | ease out |

The free-line count shows 15 from 0 ms. In World 8 the seventh stone wakes the same way: the six
stones walk to their places on seven points, and the seventh rises at the top left.

## The rest of a level

### Danger lines

On the player's turn, every free line that would close one of the player's own triangles is
dashed in Ember ([`board.md`](board.md#the-pieces)). 0 ms is the moment the player's turn begins
with a danger line that was not there on their last turn: the computer's thread has settled, 600
ms after its 0.

<img src="motion/danger-light.gif" width="360" alt="Animation: the player's line 3 to 5 and the gnome's answer; then two dashed Ember danger lines draw in from their stones, pulse three times and stay still">

[Same in the dark version](motion/danger-dark.gif)

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | `sfx_danger`. The gnome turns smug. | |
| 0 to 250 | Each new danger line is drawn in from both its stones towards its middle. | ease out |
| 0 to 300 | The note fades in: "A dashed line would close your own triangle." | ease out |
| 250 to 4,750 | Three beats of 1,500 ms: the dashes thicken from 3 to 4.5 dp and back. The dashes don't move. | ease in-out |
| 4,750 | Everything is still. | |

- Danger lines that were already there on the player's last turn show at once and don't pulse.
  If any line is new, only the new ones draw in and pulse, and `sfx_danger` plays once.
- Danger lines show only on the player's turn. They go at once when the player picks a line or
  confirms a charm.
- Danger lines see only what the player sees: a fogged line never makes one.
- **Safe lines low.** The first time in a game that the player's turn begins with 2 safe lines or
  fewer, `sfx_safe_low` plays at that turn's 0, 150 ms after `sfx_danger` when both start. In a
  boss level the music crossfades to `music_boss_tense` over 2,000 ms from there, and back to
  `music_boss` over 2,000 ms when the round ends.

### Charms

**Before Confirm.** The charm button is a slab: it sinks onto its foot when pressed and rises
when let go ([Small moves](#small-moves)). Letting go opens the core's charm preview, a card that
slides up over the note and the charm bar in 300 ms (ease out) and leaves in 200 ms (ease in). A
tapped target gets a dashed Graphite loop round its middle, drawn in 150 ms. 0 ms of every charm
is the moment the player lets go of the preview's confirm button (Snip it, and so on).

**At Confirm,** for every charm: the preview leaves, the charm's count drops by one and swells to
135% and back in 200 ms. At 0 left, the slab blends to the Board colour and its icon and count to
Graphite in 200 ms. The gnome turns surprised. A charm other than Firefly is the player's move:
the danger lines go and the turn mark moves to the opponent, as after a line.

<img src="motion/snip-light.gif" width="360" alt="Animation: the player presses the Snip slab, which sinks and rises; the preview slides up; the player taps their line 3 to 5 and then Snip it; the thread is cut in the middle and both halves pull back into their stones; the danger lines go and the turn passes to the gnome">

[Same in the dark version](motion/snip-dark.gif)

**Snip** erases one of the player's own lines.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | `sfx_snip`. Light vibration. | |
| 0 to 80 | The cut: two short Pencil strokes cross at the thread's middle. | ease out |
| 80 to 380 | The thread parts at the cut and each half pulls back into its stone, going slack (its sag doubles) as it goes. | ease in |
| 380 | The path is free: the free-line count goes up by one. | |
| 380 to 480 | The cut's strokes shrink away. | ease in |

**Firefly** marks every line that still wins; if none does, the lines that put off the loss
longest. It doesn't use the player's turn, so the turn mark stays.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | `sfx_firefly`: its three notes at 0, 60 and 120. Light vibration. | |
| 0, 60, 120 | Three Ember pale specks leave the charm button, one with each note, and fly to the board in 300 ms each. | ease in-out |
| 300 to 500 | Each marked line gets a band of Ember pale, 9 dp wide, under its path, drawn from its middle outwards. The bands stay. | ease out |
| The player's line lands, 0 to 150 | The bands shrink back to their middles. | ease in |

**Gnome** moves any line to a free path; the line keeps its owner.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 to 100 | The thread tightens: its sag goes to 0. | ease out |
| 100 to 400 | It hops to its new path on an arc 16 dp high. When the two paths share a stone, that end stays on it and the other swings. | ease in-out |
| 320 | `sfx_gnome`: its first note; its second, 80 ms later, lands with the line. | |
| 400 | The line lands. Light vibration. | |
| 400 to 520 | It sags past its rest, to 5% of its length. | ease out |
| 520 to 700 | It settles to its rest. | ease in-out |

**Magpie** gives one of the player's lines to the opponent.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | `sfx_magpie`. Light vibration. | |
| 0 to 150 | The thread lifts, as if caught by a wing: its sag goes from 3.5% to −3% (it bows upwards). | ease out |
| 0 to 400 | The opponent's ink runs along it from one end to the other. | ease in-out |
| 150 to 450 | It falls back to its rest. | ease in-out |

**After launch** (Worlds 5 to 7), a first proposal, settled when those worlds are planned:

- **Pebble:** the pebble drops onto the middle of the path, from 60% to its size and from 12 dp
  above, 0 to 150 (ease in); `sfx_pebble` and a light vibration at 150; its dotted path is drawn
  out from it to both stones, 150 to 350 (ease out).
- **Snooze:** `sfx_snooze` at 0; the turn mark moves to the opponent, 0 to 200, as after a line.
  Nothing on the board moves.
- **Twin Spin:** `sfx_twin` at 0; a small standing stone carved "×2" grows in beside the
  opponent's name, 0 to 300 (ease out). After the opponent's first line it shows "×1"; after the
  second it shrinks away in 150 ms (ease in).

### A boss's announced trick

A boss announces its charm one full turn ahead, with a note and a mark on the target
([Charms](../start-here.md#charms)). 0 ms of the announcement is the moment the boss's line has
settled, on the turn it announces.

<img src="motion/trick-light.gif" width="360" alt="Animation: the Gnome Gang draws a line, then announces: a Moss loop is tied round the player's line 3 to 5, Moss dots mark the free path 0 to 5, and the note says The Gnome Gang will move this line; the player draws a line that leaves the mark whole; the gang's trick: the mark goes, the line tightens, hops to the marked path and settles">

[Same in the dark version](motion/trick-dark.gif)

**The announcement**

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | `sfx_boss_turn`. The boss's face is smug. | |
| 0 to 300 | The mark is drawn. On a line: a loop of Moss thread tied round its middle, with two short loose ends. On a free path: Moss dots along it, drawn from its middle out. The marks stay still. | ease in-out |
| 150 to 450 | The note fades in, one line naming the trick: "Thistle will snip this line.", "The Gnome Gang will move this line.", "Magpie will give you this line." | ease out |

**The trick.** 0 ms is the moment the boss's thinking time ends on its next turn.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 | The boss's face shows its trick. | |
| 0 to 150 | The marks shrink away. | ease in |
| 0 to 200 | The note fades out. | ease in |
| 0 onwards | The charm plays as the player's would, with its sound and vibration at the same times: Thistle's Snip on its own line, the Gang's Gnome on the player's line, Magpie's Magpie on its own line (Moss gives way to Ember). | as the charm |
| the charm's end | The boss's face goes back to smug. | |

**The trick fizzles.** When the player's answer makes the marked target illegal, the charm is
spent and the boss draws a line instead ([decision 0009](../decisions/0009-a-broken-mark-fizzles.md)).
0 ms is the same moment as the trick's.

| Time | What moves | Easing |
| --- | --- | --- |
| 0 to 250 | The loop comes undone: it opens at the knot and its ends fall 10 dp and shrink. Dots on a path shrink back to its middle. | ease in |
| 0 | The boss's face turns sulky. | |
| 0 to 300 | The note says "The trick fizzled." It stays until the player's next line. | ease out |
| 600 | The boss's line starts, as the computer's line. | |

The fizzle is silent: the boss's line that follows is heard.

**Bog Wisp** (World 2) announces nothing: its trick is how its lines are drawn. A fogged line
spins out as two thin Graphite strokes with `sfx_fog` in place of `sfx_line`
([A line spun like thread](#a-line-spun-like-thread)).

### End of a game

0 ms is the moment the game is over and its last moment has played out: the closed triangle's
1,100 ms, or, for a draw, the last line's 600 ms.

<img src="motion/end-win-light.gif" width="360" alt="Animation: after the gnome's closed triangle, Pause and the charm bar leave, the result card slides up, You won! is written in, two stars drop in and turn Ember, the third is drawn in outline">

[Same in the dark version](motion/end-win-dark.gif). The loss:
[light](motion/end-loss-light.gif), [dark](motion/end-loss-dark.gif).

| Time | What moves | Easing |
| --- | --- | --- |
| 0 to 250 | Pause slides up off the screen and the charm bar slides down off it. | ease in |
| 0 to 300 | Fogged lines are revealed: each one's two strokes draw together into one thread, blending from Graphite to Moss. Silent. | ease in-out |
| 300 | `sfx_win`, `sfx_lose` or `sfx_draw`. The music drops to half volume until it ends. | |
| 300 to 600 | The result card, a stone slab, slides up from below over the foot of the board. Its buttons work at once. | ease out |
| 600 to 900 | The heading is written in, left to right: "You won!" in Ember, "You lost" in Pencil, "A draw!" in Pencil. | linear |
| 900 + 300 per star | Each earned star drops in: from 115% and 10 dp above to its place, in 200 ms. As it lands, `sfx_star` and a light vibration. | ease in |
| | A star not earned is drawn in outline in 200 ms. | linear |
| 1,800 | Done. | |

- **A loss** shows "Why did I lose?" beside Retry. Its replay of the turning point is the result
  screen's ([Why did I lose?](../start-here.md#why-did-i-lose)).
- **A draw** (4 and 5 points, or with pebbles): at 0, before the card, each stone nods in turn,
  clockwise from stone 0, 60 ms apart, to 106% and back in 200 ms. The tutorial's lesson 3
  celebrates it with this card.
- **A boss round that isn't the last** has no card. At 300 the round's stone in the top row is set
  down, from 115% to its size in 200 ms (ease in), filled Ember if the player won it, with
  `sfx_win` or `sfx_lose`. From 600 to 900 every thread pulls back into the stone it started
  from, as a snipped thread does, and the hatching, scribble and crack blend to the Board colour
  (ease in). At 1,200 the note says "Round 2" (or 3) and the next round begins; in World 8 the
  next stone wakes first.

## Small moves

- **The turn mark.** At 0 of a line or a charm that uses the turn, the thread under the side that
  moved goes at once, and a new one is drawn left to right under the other side's name in 200 ms
  (ease out). Silent.
- **A slab pressed** (every button drawn as a stone slab, [decision 0012](../decisions/0012-parts-drawn-as-rune-stones.md)):
  it sinks 5 dp onto its foot in 50 ms (ease out) when the finger goes down, and rises in 120 ms
  (ease out) when it lifts. A finger that slides off rises it without acting. Silent: buttons make
  no sound ([`sound.md`](sound.md), rule 2).
- **Notes** under the player's row fade in over 300 ms while rising 8 dp (ease out), and fade out
  in 200 ms (ease in). Silent.
- **The computer thinks** with nothing moving: the turn mark under its name says whose turn it is.

## Faces

The opponent's face follows the game. The gnome has six moods and three strengths
([`worlds.md`](worlds.md#items-shared-by-every-world)); a boss has three faces (smug, doing its
trick, beaten). Each change rocks the round picture once inside its stone ring: 4° each way and
back to straight in 300 ms, smaller each swing. Faces have no voices.

| Moment | The gnome | A boss |
| --- | --- | --- |
| The level opens; a new turn with nothing below | its strength face (sleepy, calm or sharp) | smug |
| The player's turn begins with a new danger line, or with 2 safe lines or fewer | smug | smug |
| The computer's turn begins with 2 safe lines or fewer for it | worried | smug |
| The player confirms a charm | surprised | smug |
| A boss announces its trick | – | smug |
| A boss plays its trick | – | its trick face, for the charm's length |
| A computer's announced charm fizzles | sulky | smug |
| The sixth stone wakes | surprised | its trick face (World 8) |
| The computer closes its triangle: the player wins | upset | beaten |
| The player closes their triangle: the computer wins | happy | smug |
| A draw | sulky | – (a boss fight can't end in a draw) |

A face stays until another row applies. A boss's beaten face comes at a round it loses, and stays
on the result card of the fight.

## Sounds by their start

Every sound of [`sound.md`](sound.md) heard in a level, and the moment that starts it.

| Sound | Starts at | Notes |
| --- | --- | --- |
| `sfx_line_1` to `_3` | 0 of a line | Moss lines at 85% speed |
| `sfx_scribble` | 600 of a closed triangle | the player's own at 85% speed |
| `sfx_danger` | 0 of new danger lines | once a turn, only for new lines |
| `sfx_safe_low` | the player's turn begins with 2 safe lines or fewer, once a game | 150 ms after `sfx_danger` if both start |
| `sfx_boss_turn` | 0 of an announcement | |
| `sfx_snip` | 0 of a Snip, the player's or Thistle's | |
| `sfx_fog` | 0 of a fogged line | in place of `sfx_line` |
| `sfx_firefly` | 0 of a Firefly | |
| `sfx_gnome` | 320 of a Gnome, the player's or the Gang's | its second note lands with the line at 400 |
| `sfx_magpie` | 0 of a Magpie, the player's or Magpie's | |
| `sfx_wake` | 500 of the sixth stone waking | its chime 800 ms in, at 1,300 |
| `sfx_win`, `sfx_lose`, `sfx_draw` | 300 of the end of a game, or of a boss round | |
| `sfx_star` | as each earned star lands | |

Deliberate silences are those of [`sound.md`](sound.md#deliberate-silences), plus the turn mark,
the slabs, the other runes answering the sixth stone, and a fizzled trick.

## Checks

The script below checks these each time it runs.

- **Nothing moves for more than 5 seconds.** The longest moment is the danger pulse, 4,750 ms.
- **A closed triangle plays out in under 1.5 s** (1,100 ms) and a tap finishes it.
- **The computer's line waits for the player's** to settle: it starts at 600 ms or later.
- **The Gnome's sound lands with its line:** `sfx_gnome` starts at 320, so its second note sounds
  at 400.
- **No moment holds the next tap.** Charms take 450 to 700 ms, the sixth stone 2,400 ms, and a tap
  finishes any of them.

## New on this page

These are proposals for the owner to agree or change:

- The thread taut while it spins, then sagging past its rest and settling; the stone it reaches
  nodding.
- The crack run in Pencil, then blending to the Board colour as the hatching fills in behind it;
  the board shaking once.
- The sixth stone waking in the tutorial and before World 8's second and third rounds, and a new
  sound for it, `sfx_wake` (a soft wood knock as it rises, a mallet chime as it wakes), added to
  [`sound.md`](sound.md#sims-sounds-made-in-code).
- Danger lines drawn in from their stones; only new ones pulse and sound.
- The boss's mark: a Moss loop tied round a target line, Moss dots on a target path; a fizzle
  undoing the knot.
- Each charm's motion, and the charm slab greying at 0 left.
- The result card as a stone slab over the foot of the board, stars dropping in as standing
  stones; a draw's stones nodding round the circle.
- The faces table.

## The mock-ups

[`motion/draw.py`](motion/draw.py) draws every GIF and strip on this page from the times above,
using D-01's board and screen ([`board/draw.py`](board/draw.py)), and checks the rules in
[Checks](#checks). It draws 25 frames a second; Google Chrome renders them and ffmpeg makes the
GIFs. The times live in one block at the top of the script: change a time there and on this page
together.

```sh
python3 docs/design/motion/draw.py              # every GIF and strip (about 6 minutes)
python3 docs/design/motion/draw.py line wake    # only the moments named
python3 docs/design/motion/draw.py --table      # print each moment's length
```

It needs Python 3, Google Chrome and ffmpeg. The two fonts are in [`fonts/`](fonts/), so the script
needs no network connection. A redraw writes the same bytes: after one, `git status` shows only
the GIFs whose moment changed. Google Fonts serves Figtree from more than one file, and each draws
slightly different letters, so the script never fetches fonts.

**On a phone.** Every GIF frame is 360 dp wide, drawn at 1.5 px per dp. Open a GIF on a phone about
360 dp wide and fit it to the screen's width: it then shows at the size the game will have.
