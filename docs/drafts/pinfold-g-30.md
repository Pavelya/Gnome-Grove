<!--
Draft of the new body for Pinfold's issue G-30 (#309 in Pavelya/dots).
Everything below this comment replaces the issue's body. The title stays
"G-30 Investigation: a shared core for paper games".
-->

**Goal:** Decide how Pinfold becomes the first game of a series of paper games: one repository
holding a shared core and one folder per game, each game released as its own app with its own
look. Write it down, so that the move itself can be split into small tasks that keep Pinfold
releasable at every step.

**Depends on:** R-07

This is an investigation for after the launch. It asks questions and records answers. It does not
move any code: the move is the follow-up tasks it proposes.

**Why**

Pinfold is the first of several paper games. The second is Sixth Stone, built on *Sim* (lines
between six points; whoever closes a triangle in their own colour loses). Its design is ready in
the [Gnome-Grove repository](https://github.com/Pavelya/Gnome-Grove): rules, solver, charms,
worlds, picture and sound prompts. Russian Wikipedia's category of paper games
([Игры на бумаге](https://ru.wikipedia.org/wiki/%D0%9A%D0%B0%D1%82%D0%B5%D0%B3%D0%BE%D1%80%D0%B8%D1%8F:%D0%98%D0%B3%D1%80%D1%8B_%D0%BD%D0%B0_%D0%B1%D1%83%D0%BC%D0%B0%D0%B3%D0%B5))
lists 17 more candidates:

| Kind | Games | What it asks of the core |
| --- | --- | --- |
| Two players, a board, a computer opponent | Dots (Pinfold), Sim (Sixth Stone), Bridg-It, Connect6, ultimate tic-tac-toe, Virus War, Sprouts, Chomp, Sticks | Turns, a computer opponent, a board view. Pinfold's code almost fits |
| A piece moving across the paper | Racetrack, paper football | Moves along paths, not marks on points |
| Hidden information | Battleship | A setup phase, a hidden board, a computer that guesses |
| Words | Balda, Hangman | Dictionaries, so one game per language |
| Solo deduction | Bulls and Cows | No opponent |

Most of what took Pinfold weeks to build has nothing to do with Dots: the map, the level card and
result, settings, stats, the Shop, Play Billing, rewarded ads and consent, analytics, crash reports,
the release pipeline, the privacy policy, store images, screenshot tests and the asset register.
Cut cleanly, each later game adds only its rules, its board, its levels and its look.

**Two risks shape every answer.** A core shaped too much like Dots, which the second game then
fights. And games that look like Pinfold with a new board, which players notice, and which Google
Play's spam policy on repetitive apps can catch.

**Design inputs**

- `docs/poc/architecture.md`
- `docs/design/`: `flows.md`, `motion.md`, `sound.md`, `money.md`, `theme-notebook.md`,
  `pieces.md`, `illustrations.md` (and its `make_pictures.py`), `cosmetics.md`
- `docs/release.md` and decision 0031 (tags, versions, keys)
- Sixth Stone: [`docs/start-here.md`](https://github.com/Pavelya/Gnome-Grove/blob/main/docs/start-here.md)
  ("Shared with the series, owned by Sixth Stone" and "What the core gives and what Sim adds"),
  [`docs/design/worlds.md`](https://github.com/Pavelya/Gnome-Grove/blob/main/docs/design/worlds.md),
  [`docs/design/illustrations.md`](https://github.com/Pavelya/Gnome-Grove/blob/main/docs/design/illustrations.md),
  [`docs/design/sound.md`](https://github.com/Pavelya/Gnome-Grove/blob/main/docs/design/sound.md)

**Steps**

1. **Sort Pinfold into three groups,** with one line on why for each part: **core** (any paper
   game needs it), **kit** (most games can use it, with settings) and **Pinfold only** (the rules
   of Dots and Pinfold's own look). Look at least at:
   - Rules: board, turns, moves, game state, notation, game record, game log, undo. What must a
     "rule set" provide?
   - Computer opponent: the search, the time limit and the strength steps can be shared; the move
     scoring belongs to each game. Sixth Stone brings an exact solver: does the opponent interface
     fit a table lookup as well as a search?
   - Campaign: worlds, levels as data, missions, stars, boosters, bosses, chests, puzzle checker,
     difficulty bench.
   - Boosters: inventory, preview, confirm, the boss's announced turn and chest drops are
     mechanics; what each booster does belongs to its game.
   - Daily puzzle: generator, day clock, streaks, sharing. Sixth Stone ships a fixed list instead of
     generating: the core must allow both.
   - Tutorial: can another game write its lessons as data?
   - Board view and input: Pinfold's board is a grid of points; Sixth Stone's is points on a polygon
     with lines between them, picked by dragging from point to point. What is left in the core
     once the grid is taken out?
   - Motion: which animations are about paper (a mark drawn, a page turned) and which about Dots
     (a ring closing).
   - Sound and haptics: shared sound events, the code-made sounds, and the sounds each game brings.
   - Screens: map, level card, result, settings, stats, shop, ads.
   - Online, analytics, crash reports, the release pipeline, the asset register, screenshot tests.
2. **Define the game's look as one thing the core reads.** Today a `GameTheme` styles the board.
   Every game needs its own look across the whole app, so the core must not assume Notebook
   anywhere. List what the look object holds, at least: paper, the two side inks and the pale inks,
   fonts, how the board is framed, how the opponent is shown (Pinfold: a photo taped above the
   board; Sixth Stone: the boss across a round board), the map's paper, and the inks the picture
   script recolours sheets into. Find every place where Notebook is hard-coded today.
3. **List what the series shares and what each game owns.** Shared: pen on paper as the medium,
   the motion rules, screen layout and flows, the sound rules, the money rules, accessibility, a
   small studio mark. Owned by each game: paper and inks, the medium (ballpoint, pencil, thread,
   chalk), the cast, the board frame, one to three signature moments, boosters drawn from its own
   rules, its music family, its source sounds. Sixth Stone's table is the worked example.
4. **Test the split on paper** against Sixth Stone (in full, from its docs) and Battleship (the most
   different: a setup phase and hidden boards). Note what the core is missing for each. Don't
   shape the core for any game beyond these: the rule is "build for game 3 when game 3 exists".
5. **Sketch the repository.** One repository, renamed from `dots` (for example to `paper-games`;
   GitHub redirects the old links): `core/`, `games/pinfold/{engine,app}`, `games/sixthstone/...`,
   the series' `docs/`. Each game's `app` is its own Android application module with its own
   permanent app ID. Every pull request runs every game's tests. Check that Gradle's
   configuration cache and CI time stay reasonable with two and with five games.
6. **Sketch releases per game.** Tags gain the game's name (`pinfold-v1.3.0`,
   `sixthstone-v0.2.0`), and the release workflow builds and uploads only that game to its own Play
   listing (decision 0031). Version numbers, signing keys, store listings, release notes and the
   issue label (`game:pinfold`) are per game. Check against Play Console Help whether the closed
   test with 12 testers for 14 days applies to every new app on a personal account, or only the
   first.
7. **Sketch the move as small tasks,** each one pull request that leaves Pinfold building, passing
   its tests and releasable. For example: create `core/` and move one package at a time; move
   Pinfold's engine and app into `games/pinfold/`; replace hard-coded Notebook with the look
   object; change the release tags; rename the repository; bring Sixth Stone in from Gnome-Grove
   (its engine and docs move unchanged).
8. **List the series decisions** the owner must take before any code moves, each a decision card:
   - the studio brand the games are released under;
   - separate apps (one per game, as sketched) or one collection app, or both later;
   - whether Shop themes are invented per game or a small set of theme ideas is offered in every
     game;
   - what happens to Pinfold's decisions that become series decisions (money, ads and consent,
     analytics, audience).
9. **List the risks:** the cost of the move, slowing Pinfold down after launch, a core shaped like
   Dots, games that look alike, one change breaking several apps.
10. **Estimate the work** in broad steps, not days.

**Done when**

- [ ] A write-up in `docs/` lists every part of Pinfold as core, kit or Pinfold only, with one line
      on why.
- [ ] It defines the look object, and lists every place Notebook is hard-coded today.
- [ ] It lists what the series shares and what each game owns.
- [ ] It checks the split against Sixth Stone and Battleship, and says what each adds or misses.
- [ ] It sketches the repository, the per-game releases and the move as a list of small tasks.
- [ ] It answers whether the 12-tester closed test applies to each new app, with a link to Play
      Console Help.
- [ ] It names the series decisions the owner must take, each opened as a decision card.
- [ ] The owner reads it and decides: go, wait, or stop. A follow-up decision card records the
      choice.

**Verified by:** Human (the owner reads the write-up and decides)
