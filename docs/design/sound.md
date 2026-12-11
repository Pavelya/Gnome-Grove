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
| Source sounds | 4 (6 files) | Suno Sounds, One Shot; a phone if Suno's isn't clean | The owner |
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

All tracks are instrumental and calm enough to think over. They share one family of instruments,
cozy folk fantasy: celesta, plucked harp, pizzicato strings, soft woodwinds, light hand
percussion. Their keys sit close together, so the music can fade from the map into a level
without a jolt.

| File to save | Plays on | Key, speed | Mood |
| --- | --- | --- | --- |
| `music_map.wav` | The map and everything over it: level card, chest, Today's puzzle, Play a game, Rules, Stats, Shop, Settings | G major, 88 BPM | warm, inviting, a little magical |
| `music_meadow.wav` | World 1 boards, the tutorial, two-player games | D major, 82 BPM | calm, sunny, welcoming |
| `music_fen.wav` | World 2 boards | E dorian, 68 BPM | misty, spacious, a little mysterious, never scary |
| `music_hollow.wav` | World 3 boards | C major, 96 BPM | bouncy, cheeky, playful |
| `music_willows.wav` | World 4 boards | D mixolydian, 84 BPM, 3/4 | airy, breezy, a little restless |
| `music_boss.wav` | Boss levels in any world | D minor, 104 BPM | mischievous tension, never scary |
| `music_boss_tense.wav` (optional) | The boss level when the player has 2 safe lines or fewer; the app crossfades to it | D minor, 104 BPM | the same track, tighter |

The daily puzzle and free play use the music of the world the player is in. Under `sfx_win`,
`sfx_lose` and `sfx_world_open` the music drops to half volume and comes back after. Loop lengths
are set when Claude cuts each loop: Suno gives little control over how long a track is.

## Before the first track or sound

1. **Subscribe to Suno Pro first.** Anything made on the free plan carries no commercial rights,
   and upgrading later doesn't change that.
2. **Count your downloads.** Pro allows 20 downloads a month. Launch needs 12 or 13: 6 or 7 tracks
   and 6 sound files. Listen in the browser and download only the version you keep. If Pinfold's
   Suno month and this one overlap, the two games share the same 20.
3. On the same day, before generating, save Suno's terms and its "Does Suno own the music I make?"
   help page as PDF: `suno-terms-YYYY-MM-DD.pdf` and `suno-ownership-YYYY-MM-DD.pdf`, with that
   day's date. Scroll to the end first, or print, so the copy isn't cut after the first screen.
   They go in `licences/` in the audio folder, and later in the repository's licence folder.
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

## The music prompts

Make `music_map` first. Then listen to each world track next to it, so they sound like one game.

**`music_map.wav`**, title `Sixth Stone Map`

```
Instrumental only, no vocals, no lyrics. Warm, inviting instrumental for a cozy fantasy puzzle game's home screen. Celesta melody, plucked harp, pizzicato strings, soft wooden flute, light hand percussion and a gentle frame drum, warm upright bass. An enchanted forest at dusk, lanterns being lit, a little magical and a little mischievous. 88 BPM, G major, steady groove throughout, a simple memorable melody that repeats, gentle and uncluttered, no build-up, no ending.
```

**`music_meadow.wav`**, title `Sixth Stone Mossy Meadow`

```
Instrumental only, no vocals, no lyrics. Calm, sunny instrumental for thinking. Light wooden flute melody, plucked harp arpeggios, soft pizzicato strings, a little glockenspiel, quiet shaker, warm upright bass. A bright open meadow at the edge of a forest, clover and daisies, relaxed and welcoming, calm enough to concentrate. 82 BPM, D major, steady and even, sparse arrangement with lots of space, same energy from start to end, no ending.
```

**`music_fen.wav`**, title `Sixth Stone Foggy Fen`

```
Instrumental only, no vocals, no lyrics. Misty, spacious instrumental. Breathy low flute melody over a soft sustained drone, slow plucked harp, quiet bowed strings, soft chimes, a very light hand drum heartbeat. A quiet marsh at dusk with fog drifting over still water, a little mysterious but gentle, never scary or dark. 68 BPM, E dorian, slow and even, lots of space between phrases, same energy from start to end, no ending.
```

**`music_hollow.wav`**, title `Sixth Stone Mushroom Hollow`

```
Instrumental only, no vocals, no lyrics. Bouncy, cheeky instrumental. Staccato bassoon melody, playful pizzicato strings, plucked harp, woodblock and light tambourine, soft tuba bass notes. Gnomes sneaking between toadstools in a mossy hollow, mischievous and playful, light on its feet, calm enough to think. 96 BPM, C major, tight steady groove throughout, short repeating phrases, no build-up, no ending.
```

**`music_willows.wav`**, title `Sixth Stone Windy Willows`

```
Instrumental only, no vocals, no lyrics. Airy, breezy instrumental in a gentle 3/4 sway. Soft string ensemble, high flute melody, wind chimes, plucked harp, light brushed hand percussion, warm cello. Willow branches swaying by a river on a windy day, leaves flying, light and a little restless but calm. 84 BPM, D mixolydian, rolling waltz rhythm throughout, simple repeating phrases, no build-up, no ending.
```

**`music_boss.wav`**, title `Sixth Stone Boss`

```
Instrumental only, no vocals, no lyrics. Playful, mischievous tension for a friendly boss duel in a cozy fantasy puzzle game. Low pizzicato strings, staccato bassoon, plucked harp ostinato, short fiddle stabs, ticking woodblock, soft frame drum hits. A forest trickster daring you to make a mistake, focused and a bit urgent but never scary or loud. 104 BPM, D minor, tight steady groove throughout, short repeating phrases, no ending.
```

**`music_boss_tense.wav`** (optional), title `Sixth Stone Boss Tense`

Made with **Cover** on our kept `music_boss`, so the melody, key and speed stay the same. If Cover
isn't offered, generate it fresh with the same prompt and keep the version closest in feel.

```
Instrumental only, no vocals, no lyrics. The same mischievous boss duel, tighter and more urgent: faster-feeling pizzicato strings, insistent bassoon, quicker fiddle stabs, steady frame drum pulse, ticking woodblock. The last few moves before someone slips, tense and focused but never scary or loud. 104 BPM, D minor, tight steady groove throughout, short repeating phrases, no ending.
```

## The source sounds

Four sounds start from a real-sounding source. Try Suno Sounds first. If Suno's version of a sound
isn't clean after three tries, record that one with a phone.

| File to save | Becomes | Suno Sounds prompt (One Shot) | Phone fallback: what to record |
| --- | --- | --- | --- |
| `fx_pen_line_1.wav`, `_2`, `_3` (three different versions) | `sfx_line_1` to `_3` | `A ballpoint pen drawing one quick straight line across a paper notebook page on a wooden table, about a third of a second long. Dry, close, quiet room, no reverb, no music.` | A straight line about 5 cm long, drawn fast in one ballpoint stroke |
| `fx_pen_scribble.wav` | `sfx_scribble` | `A ballpoint pen quickly scribbling back and forth over one small spot on a paper notebook page, like crossing something out, about half a second long. Dry, close, no reverb, no music.` | A fast scribble over a 2 cm spot, about half a second |
| `fx_scissors_snip.wav` | `sfx_snip` | `One single snip of small metal craft scissors cutting a cotton thread. Short and crisp, dry, close, quiet room, no reverb, no music.` | Small scissors cutting a piece of thread once, close to the phone |
| `fx_wing_flap.wav` | `sfx_magpie` | `A single quick flap of a small bird's wings taking off, a soft feathery whoosh about a third of a second long. Dry, close, no birdsong, no reverb, no music.` | A folded sheet of paper flapped once, quickly, near the phone |

### With Suno Sounds

1. In Suno, open **Create**, then **Sounds** (a beta mode; its place in the menu may move), and
   choose **One Shot**.
2. Paste the prompt exactly. Each generation gives two versions.
3. Keep a version only if it's the sound alone: no hiss, no echo, no music, no voice, and a clean,
   quick end. Generate again if not, up to three times.
4. Download each kept version as WAV and name it as in the table. For the pen line, keep three
   versions that sound slightly different.
5. Add an entry for each to `audio_log.txt` ([Choosing and saving](#choosing-and-saving)).

### With a phone

- A quiet room, windows shut, fans and music off, the phone in flight mode.
- A school notebook open on a wooden table; the phone on a folded cloth 20 to 30 cm away, its
  microphone towards the page.
- The recorder app at its best quality (Voice Memos on iPhone: Settings, Apps, Voice Memos, Audio
  Quality, Lossless).
- Start recording, stay silent for 2 seconds (Claude uses that to remove the room's hiss), make the
  sound 5 times about 1 second apart, and stop.
- Name the file as in the table without the number, for example `fx_pen_line.m4a`. Claude cuts the
  takes and keeps the cleanest (three for the pen line).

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
  made with: Suno Sounds (or: phone recording)
  date: YYYY-MM-DD
  link: https://suno.com/song/...
  prompt changes: none
```

## Naming and storing

Every file is named in the tables above. Never rename one. The files are made outside the
repository, in one folder that you back up and keep:

```
~/Sixth Stone audio/
  audio_log.txt
  music/      music_*.wav, full length
  sounds/     fx_*.wav (Suno Sounds) or fx_*.m4a (phone)
  licences/   suno-terms-YYYY-MM-DD.pdf, suno-ownership-YYYY-MM-DD.pdf
```

This folder is the master copy. Only the finished, compressed files enter the repository: Claude
cuts the loops, trims the effects, matches loudness, converts them to the core's format and names
them `music_*` and `sfx_*` as on this page. That happens after the move, once the core's sound
format exists, in a card of its own. Until then the files stay in this folder.

### Checking the folder

The CLI checks the folder against this page and says what is missing or wrong:

```sh
./gradlew :cli:installDist
cli/build/install/cli/bin/cli audio                     # ~/Sixth Stone audio
cli/build/install/cli/bin/cli audio "<another folder>"  # a copy elsewhere
```

It checks each file in the [launch checklist](#launch-checklist):

- its name and folder
- that it reads as a WAV, isn't silent and is long enough: a track at least 1 minute, a sound at
  least as long as the shortest sound made from it
- that the three pen lines are three different files
- its entry in `audio_log.txt`, with every field filled in and Shazam "no match"
- the two Suno PDFs, saved on the same day, before any file's log date

A phone recording (`fx_*.m4a`) counts in place of its WAVs. The check can't hear: a voice, a
familiar melody, hiss or echo are still for your ears.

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
| 8–10 | `fx_pen_line_1.wav`, `_2`, `_3` | Suno Sounds, or a phone |
| 11 | `fx_pen_scribble.wav` | Suno Sounds, or a phone |
| 12 | `fx_scissors_snip.wav` | Suno Sounds, or a phone |
| 13 | `fx_wing_flap.wav` | Suno Sounds, or a phone |

Everything else at launch is made in code or comes from the core.

## After launch: Worlds 5 to 8

Made in a later Suno month, with the same settings and the same family of instruments.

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
