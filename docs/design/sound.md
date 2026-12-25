# Sound

Every sound in Sixth Stone at launch, with where it comes from and, for anything made with Suno,
the exact prompt and the name to save it under. There are 6 music tracks (plus 1 optional), 4
source sounds that become Sim's board sounds, Sim's sounds made in code, and the core's sounds
that Sim reuses. Which world needs what is on [`worlds.md`](worlds.md). The sounds of Worlds 5 to
8 are at the end.

## What comes from where

| Group | Count | Made with | Who makes it |
| --- | --- | --- | --- |
| Music | 6 tracks, 1 optional | Suno, song mode | The owner, from the prompts below |
| Source sounds | 4 (6 files) | Suno Sounds, One Shot | The owner |
| Sim's sounds made in code | 4 | A script, from the recipes below | Claude |
| The core's sounds | 9 | Already in the core | Nobody |

Board sounds belong to the board theme, music to the world (`worlds.md`, "Two words"). Sixth Stone
launches with one theme, its own look, Moss and Ember (`worlds.md`, decision 6), and this page lists
its board sounds. Shop themes that come later make theirs in code.

## Rules for all sound

The core's sound rules hold. The ones that shape this page:

1. **The game works on mute.** Every moment is carried by the animation and the vibration.
2. **Few sounds in a level.** Only a line drawn, a closed triangle, danger, low safe lines, a boss's
   trick, the charms and the sixth stone waking make a sound. Buttons, notes and cards are silent.
3. **Pen and paper, and soft notes.** Things happening on the board sound like a pen on paper.
   Rewards and warnings are soft notes made in code.
4. **Notes that fit every track.** Notes made in code use only D, E, G and A. So every music
   track is in a key that holds all four: the keys below are chosen for that.
5. **A sound heard every turn never sounds the same twice:** the line has three takes, played in
   turn at 95% to 105% speed.
6. **Two players on one phone:** Ember lines play at normal speed, Moss lines (the computer's
   too) at 85%, so the opponent's move sounds a little lower.
7. **Same loudness in every file:** every effect is normalised to -22 LUFS over its loudest 400 ms.

## Sound effects in a level

When each sound starts, to the millisecond, is on [`motion.md`](motion.md#sounds-by-their-start). "Volume" is "half"
for sounds heard often and "full" for the rest.

| Sound | When it plays | Length | Volume | Made from |
| --- | --- | --- | --- | --- |
| `sfx_line_1`, `_2`, `_3` | A line is drawn. Ember at normal speed, Moss at 85% | 200 to 350 ms | half | `fx_pen_line` (Suno Sounds) |
| `sfx_scribble` | A closed triangle is scribbled over. The player's own at 85% speed, lower | 500 ms | full | `fx_pen_scribble` (Suno Sounds) |
| `sfx_danger` | A danger line shows | 300 ms | full | Core (Pinfold's `sfx_threat`) |
| `sfx_safe_low` | The player's safe lines drop to 2. Once a game | 200 ms | half | Core (Pinfold's `sfx_dots_low`) |
| `sfx_boss_turn` | A boss announces its trick, one turn ahead | 800 ms | full | Core |
| `sfx_draw` | A game ends in a draw (4 or 5 points, or a board with pebbles) | 800 ms | full | Core |
| `sfx_wake` | The sixth stone wakes: tutorial lesson 4, and World 8's boss before rounds 2 and 3 | 1,500 ms | full | Code (recipe below) |

## Charms and boss tricks

A charm's sound plays when the player confirms it. A boss doing its trick plays the sound of the
charm it gives, so the player learns the sound before winning the charm. Bog Wisp is the one
exception: its fog has its own sound, and Firefly keeps `sfx_firefly`.

| Sound | Plays for | Length | Volume | Made from |
| --- | --- | --- | --- | --- |
| `sfx_snip` | Snip; Thistle's trick | 150 to 250 ms | full | `fx_scissors_snip` (Suno Sounds) |
| `sfx_fog` | Bog Wisp hiding lines | 700 ms | full | Code (recipe below) |
| `sfx_firefly` | Firefly | 500 ms | full | Code (recipe below) |
| `sfx_gnome` | Gnome; the Gnome Gang's trick | 300 ms | full | Code (recipe below) |
| `sfx_magpie` | Magpie; the Magpie's trick | 300 to 400 ms | full | `fx_wing_flap` (Suno Sounds) |

## After a level and on the map

All from the core, unchanged: `sfx_win`, `sfx_lose`, `sfx_star`, `sfx_world_open`, `sfx_reward`.

## Deliberate silences

| Moment | Why silent |
| --- | --- |
| Touching a point, and the line following the finger while dragging | It happens on almost every move; the line's own sound plays when it lands |
| The danger warning's pulses after the first | One sound as it shows is enough |
| The safe-line counter changing | It changes every turn |
| Fogged lines revealed at the end of a round | The result sound plays right after |
| The gnome's or a boss's face changing | Faces have no voices |
| A tap on a line that can't be drawn | The tap simply does nothing; a buzz would scold |

## Music

All tracks are instrumental background music. On the boards a steady acoustic groove carries each
track and the melody comes in short motifs, so the music keeps the player company without asking
to be listened to. The tracks share one family of instruments, cozy acoustic folk: acoustic
guitars, mandolin, upright bass, brushed drums, marimba, flute, clarinet, fiddle and harp; the map
track adds celesta and pizzicato strings. Their keys sit close together, so the music can fade from
the map into a level without a jolt.

| File to save | Plays on | Key, speed | Mood |
| --- | --- | --- | --- |
| `music_map.wav` | The map and everything over it: level card, chest, Today's puzzle, Play a game, Rules, Stats, Shop, Settings | G major, 88 BPM | warm, inviting, a little magical |
| `music_meadow.wav` | World 1 boards, the tutorial, two-player games | D major, 108 BPM | sunny, bouncy, easygoing |
| `music_fen.wav` | World 2 boards | E dorian, 98 BPM | sneaky and curious, a touch of mystery, never scary |
| `music_hollow.wav` | World 3 boards | A dorian, 104 BPM | cheeky, bouncy, mischievous |
| `music_willows.wav` | World 4 boards | D mixolydian, 112 BPM | breezy, skipping, a little restless |
| `music_boss.wav` | Boss levels in any world | D minor, 108 BPM | a sly minor-key swing, focused, never scary |
| `music_boss_tense.wav` (optional) | The boss level when the player has 2 safe lines or fewer; the app crossfades to it | D minor, 108 BPM | the same track, tighter |

The keys and speeds are the ones the prompts ask for. Suno doesn't always keep them, so the card
that cuts the loops measures each track: its key must still hold D, E, G and A (rule 4).

The daily puzzle and free play use the music of the world the player is in. Under `sfx_win`,
`sfx_lose` and `sfx_world_open` the music drops to half volume and comes back after. Loop lengths
are set when Claude cuts each loop: Suno gives little control over how long a track is.

### What makes board music

Pinfold's sound page ("What the board music takes from other games") has the longer story. In
short:

- **A groove, not a piece.** Slow tempos, a lead melody and "lots of space" come out as music to sit
  and listen to, like a study playlist. A rhythm section that carries the track, with short motifs
  that come and go, stays in the background.
- **100 to 120 BPM.** Lively but never hurrying the player.
- **Steady from start to end,** with no build-up, climax or ending, so a loop can be cut from the
  middle.
- **Nothing childish:** no comic lead instruments, no toy sounds, not everything in C major.
- **Say what to play; exclude the rest.** Suno reads every word in the Style box as something to
  include, even after "no", so unwanted sounds go in the Exclude box.

## Before the first track or sound

1. **Subscribe to Suno Pro first.** Anything made on the free plan carries no commercial rights,
   and upgrading later doesn't change that.
2. **Count your downloads.** Pro allows 20 downloads a month. Launch needs 11 to 13: 6 or 7 tracks
   and 5 or 6 sound files. Listen in the browser and download only the version you keep. If Pinfold's
   Suno month and this one overlap, the two games share the same 20.
3. **Save the terms of the day.** Pinfold's licence folder already holds the whole of Suno's terms
   (`docs/licences/suno-terms-2026-09-06.pdf`, last revised 2026-08-10) and its help pages on
   ownership. Sixth Stone moves into that repository, so those copies serve both games. On each
   day you make files, before generating, open [suno.com/terms](https://suno.com/terms):
   - If the top still says "Date of Last Revision: August 10, 2026", save only the first screen as
     PDF: `suno-terms-first-screen-YYYY-MM-DD.pdf`, with that day's date. It shows the saved
     revision was in force that day.
   - If the date has changed, save the whole page instead (scroll to the end first, or print):
     `suno-terms-YYYY-MM-DD.pdf`, and say so in the pull request: the new terms need reading.

   The copy goes in `licences/` in the audio folder.
4. Keep the receipt or a screenshot of the plan and its dates privately. It shows personal
   details, so it never enters the repository.

## Settings for every track

Every track is instrumental, with no voice of any kind. Three things make sure of it: the
**Instrumental** switch, the first words of each prompt, and the Exclude list.

- **Custom** mode, the newest model Suno offers that day.
- **Instrumental: on.** Check it before every generation. If the switch is missing, type only
  `[Instrumental]` in the lyrics box. Never leave the lyrics box empty with the switch off.
- **Style:** the track's prompt below, pasted exactly.
- **Exclude** (the same for every track):

  ```
  vocals, lyrics, singing, rap, choir, humming, vocal chops, vocal samples, spoken word, EDM drop, heavy drums, distorted guitar, electric guitar, fade out
  ```

- **Weirdness** about 35% and **Style influence** about 65%, if the sliders show. A starting point,
  not a rule.
- **Title:** as given below. The title doesn't change the music.
- Never use Upload, Cover or Persona with anything that isn't ours. Cover is used only once, for
  the optional `music_boss_tense`, on our own `music_boss`.

## Settings for every track

Every track is instrumental, with no voice of any kind. Three things make sure of it: the
**Instrumental** switch, the first words of each prompt, and the Exclude list.

- **Custom** mode, model **v6**.
- **Instrumental: on.** Check it before every generation. If the switch is missing, type only
  `[Instrumental]` in the lyrics box. Never leave the lyrics box empty with the switch off.
- **Style:** the track's prompt below, pasted exactly.
- **Exclude** for `music_map`:

  ```
  vocals, lyrics, singing, rap, choir, humming, vocal chops, vocal samples, spoken word, EDM drop, heavy drums, distorted guitar, electric guitar, fade out
  ```

  For the board and boss tracks, a longer list with the words that make music childish, sleepy or
  concert-like:

  ```
  vocals, lyrics, singing, rap, choir, humming, vocal chops, vocal samples, spoken word, EDM drop, heavy drums, distorted guitar, electric guitar, fade out, lullaby, nursery rhyme, cartoon, kazoo, toy piano, whistling, ukulele, ambient, lo-fi, build-up, outro, classical, orchestral, solo
  ```

- **Weirdness** about 25% and **Style influence** about 75% for the board and boss tracks; about
  35% and 65% for `music_map`. **Variety** 0 and **Max Mode** on, if they show. A starting point,
  not a rule.
- **Title:** as given below. The title doesn't change the music.
- Never use Upload, Cover or Persona with anything that isn't ours. Cover is used only once, for
  the optional `music_boss_tense`, on our own `music_boss`.

## The music prompts

Make `music_map` first. Then listen to each world track next to it, so they sound like one game.

**`music_map.wav`**, title `Sixth Stone Map`

```
Instrumental only, no vocals, no lyrics. Warm, inviting instrumental for a cozy fantasy puzzle game's home screen. Celesta melody, plucked harp, pizzicato strings, soft wooden flute, light hand percussion and a gentle frame drum, warm upright bass. An enchanted forest at dusk, lanterns being lit, a little magical and a little mischievous. 88 BPM, G major, steady groove throughout, a simple memorable melody that repeats, gentle and uncluttered, no build-up, no ending.
```

**`music_meadow.wav`**, title `Sixth Stone Mossy Meadow`

```
Instrumental only, no vocals, no lyrics. Bouncy, sunny acoustic folk-pop groove for a cozy puzzle game level, background music that stays out of the way. Strummed acoustic guitar and mandolin keep a light, happy rhythm, marimba and plucked harp play short playful motifs that come and go, warm upright bass with a bouncy line, light drum kit with brushes, shaker and soft hand claps, a few glockenspiel sparkles. A sunny meadow at the edge of a forest, cheerful and easygoing, grown-up fun. 108 BPM, D major, one steady groove from start to end, same energy all the way through, the rhythm carries the track, loops smoothly.
```

**`music_fen.wav`**, title `Sixth Stone Foggy Fen`

```
Instrumental only, no vocals, no lyrics. Light, sneaky acoustic groove with a touch of mystery for a cozy puzzle game level, background music that stays out of the way. Muted plucked nylon guitar ostinato and marimba keep a soft, steady pulse, upright bass with a walking line, brushed drum kit with rim clicks and a shaker, breathy low flute and vibraphone trading short curious motifs that come and go, a few kalimba drops like fireflies. A misty marsh at dusk, fog drifting over still water, curious and a little mischievous, never scary, grown-up fun. 98 BPM, E dorian, one steady groove from start to end, same energy all the way through, the rhythm carries the track, loops smoothly.
```

**`music_hollow.wav`**, title `Sixth Stone Mushroom Hollow`

```
Instrumental only, no vocals, no lyrics. Cheeky, bouncy acoustic folk-funk groove for a cozy puzzle game level, background music that stays out of the way. Funky strummed acoustic guitar with muted chops, bouncy upright bass, tight brushed drum kit with woodblock, tambourine and soft hand claps, marimba and clarinet trading short playful motifs that come and go, a few plucked harp flourishes. Gnomes sneaking between toadstools in a mossy hollow, mischievous and playful, light on its feet, grown-up fun. 104 BPM, A dorian, one tight groove from start to end, same energy all the way through, the rhythm carries the track, loops smoothly.
```

**`music_willows.wav`**, title `Sixth Stone Windy Willows`

```
Instrumental only, no vocals, no lyrics. Breezy, skipping acoustic folk-pop for a cozy puzzle game level, easygoing background music. Strummed acoustic guitar and mandolin, bouncy upright bass, light drum kit with brushes and tambourine, fiddle and wooden flute trading short motifs that come and go, soft wind chimes. A windy day by the river, willow leaves flying, light and a little restless, grown-up. 112 BPM, D mixolydian, one steady groove from start to end, same energy all the way through, loops smoothly.
```

**`music_boss.wav`**, title `Sixth Stone Boss`

```
Instrumental only, no vocals, no lyrics. Sly, tense minor-key acoustic swing for a friendly boss duel in a cozy puzzle game. Fast-strummed acoustic rhythm guitar, walking upright bass, brushed snare with rim clicks, clarinet and fiddle trading short sneaky motifs, a ticking woodblock. A trickster's game in the forest, focused and a little urgent, never scary or loud, grown-up. 108 BPM, D minor, one steady groove from start to end, same energy all the way through, loops smoothly.
```

**`music_boss_tense.wav`** (optional), title `Sixth Stone Boss Tense`

Made with **Cover** on our kept `music_boss`, so the melody, key and speed stay the same. If Cover
isn't offered, generate it fresh with the same prompt and keep the version closest in feel.

```
Instrumental only, no vocals, no lyrics. The same sly minor-key acoustic swing, tighter and more urgent: harder-strummed rhythm guitar, insistent walking upright bass, busier brushed snare with rim clicks, quicker clarinet and fiddle motifs, steady ticking woodblock. The last few moves before someone slips, tense and focused, never scary or loud, grown-up. 108 BPM, D minor, one steady groove from start to end, same energy all the way through, loops smoothly.
```

## The source sounds

Four sounds start from a real-sounding source, made with Suno Sounds.

| File to save | Becomes | Suno Sounds prompt (One Shot) |
| --- | --- | --- |
| `fx_pen_line_1.wav`, and `_2`, `_3` if needed: three different strokes between them | `sfx_line_1` to `_3` | `A ballpoint pen drawing one quick straight line across a paper notebook page on a wooden table, about a third of a second long. Dry, close, quiet room, no reverb, no music.` |
| `fx_pen_scribble.wav` | `sfx_scribble` | `A ballpoint pen quickly scribbling back and forth over one small spot on a paper notebook page, like crossing something out, about half a second long. Dry, close, no reverb, no music.` |
| `fx_scissors_snip.wav` | `sfx_snip` | `One single snip of small metal craft scissors cutting a cotton thread. Short and crisp, dry, close, quiet room, no reverb, no music.` |
| `fx_wing_flap.wav` | `sfx_magpie` | `A single quick flap of a small bird's wings taking off, a soft feathery whoosh about a third of a second long. Dry, close, no birdsong, no reverb, no music.` |

### With Suno Sounds

1. In Suno, open **Create**, then **Sounds** (a beta mode; its place in the menu may move), and
   choose **One Shot**.
2. Paste the prompt exactly. Each generation gives two versions.
3. Keep a version only if it's the sound alone: no hiss, no echo, no music, no voice, and a clean,
   quick end. Generate again if not, as often as it takes: only downloads count against the 20.
4. Download each kept version as WAV and name it as in the table. Suno Sounds often puts several
   strokes in one file of a few seconds: that's fine, as Claude cuts the takes. For the pen line,
   keep one or two files with at least three clean strokes between them.
5. Add an entry for each to `audio_log.txt` ([Choosing and saving](#choosing-and-saving)).

## Sim's sounds made in code

Claude makes these with the core's effects script; the recipe is their prompt. The building
blocks are the core's: **mallet** (a soft felt mallet on a small metal bar), **pluck** (a soft
nylon string) and **wood** (a short hollow knock). D5 is the D above middle C.

| Sound | Recipe | Length |
| --- | --- | --- |
| `sfx_fog` | Pluck D3 and A3 together, soft, with a slow wobble in pitch and a long fade | 700 ms |
| `sfx_firefly` | Mallet A5, D6, E6, 60 ms apart, soft, the last held | 500 ms |
| `sfx_gnome` | Pluck G4, then D5 80 ms later, short and bouncy | 300 ms |
| `sfx_wake` | Wood, a soft low knock as the stone rises; 800 ms later mallet D5, then A5 100 ms after it, soft, the last held | 1,500 ms |

## Choosing and saving

1. Generate 2 to 4 versions of each track. Keep the one with the steadiest middle: Claude cuts the
   loop from the middle, so the start and the ending don't matter.
2. Reject any version with a voice anywhere in it, even a short "ooh", a hum or a whisper, and any
   with a melody that sounds familiar. Listen to the whole track: a voice sometimes comes in only
   near the end.
3. Run the kept version through a song-recognition app (for example Shazam). A match means:
   reject it and generate again.
4. Download the kept version as WAV and name it as in the table. Each download counts against the
   20 a month.
5. Add its entry to `audio_log.txt`, at the top of the audio folder. If you changed a prompt, the
   log holds the prompt you actually used; that one goes in the asset register.

```
music_map.wav
  made with: Suno song
  date: YYYY-MM-DD
  link: https://suno.com/song/...
  model: (the model name Suno showed)
  prompt changes: none
  Shazam: no match

fx_pen_line_1.wav
  made with: Suno Sounds
  date: YYYY-MM-DD
  link: https://suno.com/song/...
  prompt changes: none
```

## Naming and storing

Every file is named in the tables above. Never rename one. The files are kept outside this
repository, in the private sources repository (CLAUDE.md, "Source files"), committed and pushed as
soon as they are kept:

```
~/school25-sources/sixthstone/audio/
  audio_log.txt
  music/      music_*.wav, full length
  sounds/     fx_*.wav (Suno Sounds)
  licences/   suno-terms-first-screen-YYYY-MM-DD.pdf, one for each day files were made
```

This folder is the master copy. Only the finished, compressed files enter the repository: Claude
cuts the loops, trims the effects, matches loudness, converts them to the core's format and names
them `music_*` and `sfx_*` as on this page. That happens after the move, once the core's sound
format exists, in a card of its own. Until then the files stay in this folder.

### Checking the folder

The CLI checks the folder against this page and says what is missing or wrong:

```sh
./gradlew :cli:installDist
cli/build/install/cli/bin/cli audio                     # ~/school25-sources/sixthstone/audio
cli/build/install/cli/bin/cli audio "<another folder>"  # a copy elsewhere
```

It checks each file in the [launch checklist](#launch-checklist):

- its name and folder
- that it reads as a WAV, isn't silent and is long enough: a track at least 1 minute, a sound at
  least as long as the shortest sound made from it
- that the pen-line files are different files
- its entry in `audio_log.txt`, with every field filled in and Shazam "no match"
- a copy of Suno's terms saved on each day a file was made, by the file's log date

The check can't hear: a voice, a familiar melody, hiss or echo are still for your ears.

## Launch checklist

| # | File | Made with |
| --- | --- | --- |
| 1 | `music_map.wav` | Suno |
| 2 | `music_meadow.wav` | Suno |
| 3 | `music_fen.wav` | Suno |
| 4 | `music_hollow.wav` | Suno |
| 5 | `music_willows.wav` | Suno |
| 6 | `music_boss.wav` | Suno |
| 7 | `music_boss_tense.wav` (optional) | Suno, Cover of our `music_boss` |
| 8–10 | `fx_pen_line_1.wav`, and `_2`, `_3` if needed | Suno Sounds |
| 11 | `fx_pen_scribble.wav` | Suno Sounds |
| 12 | `fx_scissors_snip.wav` | Suno Sounds |
| 13 | `fx_wing_flap.wav` | Suno Sounds |

Everything else at launch is made in code or comes from the core.

## After launch: Worlds 5 to 8

Made in a later Suno month, with the same settings, the same family of instruments and the board
style above ([What makes board music](#what-makes-board-music)).

| File | World | Key, speed | Prompt idea |
| --- | --- | --- | --- |
| `music_brook.wav` | 5 Stony Brook | G major, 86 BPM | Marimba, plucked harp, gentle water textures, soft clarinet |
| `music_glade.wav` | 6 Moonlit Glade | D major, 70 BPM | Celesta, music box, soft warm pad, slow low strings; dreamy but awake |
| `music_oaks.wav` | 7 Twin Oaks | A dorian, 100 BPM | A lively fiddle, bodhrán, plucked harp, quick and playful |
| `music_heartwood.wav` | 8 The Heartwood | G major, 76 BPM | Cover of our `music_map`: the main melody, full and solemn, strings and low woodwinds |
| `fx_pebble_drop.wav` | 5 (Pebble) | — | Suno Sounds: a small smooth stone set down once on a wooden table |

Snooze (World 6) and Twin Spin (World 7) are made in code: `sfx_snooze` is mallet A5, G5, E5,
200 ms apart, soft; `sfx_twin` is `sfx_line` twice, 120 ms apart. The full prompts are written
when those worlds are planned.
