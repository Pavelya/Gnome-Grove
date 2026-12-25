# Sixth Stone

Sixth Stone is a future Android game built on the paper-and-pencil game *Sim*: two players take
turns drawing lines between six points, and whoever closes a triangle in their own colour loses.
This repository holds its rules, solver and computer opponent as plain Kotlin, and a terminal
version. There is no Android app here: the app is built later on the series' shared core, and this
repository's code moves there (Pinfold's F-23).

**The plan is [`docs/start-here.md`](docs/start-here.md).** Read it before planning anything.

## Layout

| Path | What it is |
|------|------------|
| `engine/` | Pure Kotlin/JVM library, package `sixthstone.engine`: rules, solver, computer opponent. The Kotlin standard library only, no Android code. |
| `cli/` | Terminal game and tools, package `sixthstone.cli`. Built on `engine`. |
| `gradle/libs.versions.toml` | Every dependency version. Dependabot updates it; don't bump versions by hand unless the task asks for it. |
| `docs/start-here.md` | The plan: the game, its rules, the solver, charms, worlds, first tasks, open decisions. Task cards are issues. |
| `docs/engine.md` | The solver and the computer: what a value means, how 6 and 7 points are searched during play, measured sizes and times. |
| `docs/design/` | Design pages: worlds, the board (`board.md`), the map (`map.md`), motion (`motion.md`), picture prompts (`illustrations.md`), sound prompts (`sound.md`). |
| `docs/decisions/` | One file per settled decision, `NNNN-short-title.md`. |
| `docs/drafts/` | Text drafted here for another repository, such as the body of Pinfold's G-30 issue. |

**Source files** live outside this repository, in the private repository `Pavelya/school25-sources`,
cloned at `~/school25-sources`: the owner's picture sheets and sound masters for every game (its
`README.md` lists the folders; Sixth Stone's are under `sixthstone/`). If it is missing, clone it:
`gh repo clone Pavelya/school25-sources ~/school25-sources`. Nothing in it ships, and nothing
secret goes in it.

## Commands

Needs JDK 21. The Gradle wrapper fetches everything else.

```sh
./gradlew :engine:test :cli:test          # engine and CLI tests
./gradlew :cli:installDist                # then: cli/build/install/cli/bin/cli version
```

**The CI command** (same as `.github/workflows/test.yml`; run it before every push):

```sh
./gradlew --continue :engine:test :cli:test :cli:installDist
```

If the machine has no JDK, push anyway and rely on CI, and say in the PR that the command was not
run locally.

## Session protocol

One session works on one issue. Given "Work on G-01" (a task ID):

1. **Read the issue.** Find its number with `gh issue list --state all --search "G-01 in:title"`,
   then `gh issue view <number> --comments`. Comments can change the task. If it depends on an
   open issue, or is labelled `blocked`, stop and say so.
2. **Branch** `task/<ID>-<slug>` from the latest `main`, e.g. `task/G-01-sim-rules`
   (`git fetch origin && git switch -c task/G-01-sim-rules origin/main`).
3. **Open the design first.** If the issue lists "Design inputs", open each before writing code.
4. **Stay within the issue.** Anything else you notice (a bug, a stale doc, a better idea) becomes
   a new issue (`gh issue create`, using the task template, titled with a new ID), not an extra
   change in this PR. A new card takes its place in the line (see "The line" below).
5. **Run the CI command** before pushing.
6. **Open a PR** with `gh pr create`, following `.github/pull_request_template.md`: `Closes #<number>`,
   what changed, and the issue's "Done when" checklist copied with each item ticked or explained.
   Items that only a person can check stay unticked, with a note on what they should do.
7. **Update the tracker, last,** once the PR is open: build and publish the page, and write this
   task's row note (see "The line" below).
8. **The owner merges.** Never run `gh pr merge`, never push to `main`, never force-push.
   After review comments, add commits to the same branch.

Labels: `agent` (checkable from the repository, CI or a script), `human` (needs the owner's eyes
or taste), `blocked`, `decision` (closes with a record in `docs/decisions/`).

## The line

Every open task has one place in one order: the tracker page "Sixth Stone tracker"
(https://claude.ai/artifact/SzZFYRJdQrVuKZpyYjkewH; the artifact tools need its slug,
`d27dbc91-eb29-46b9-a6a5-23d0ca2cd9b8`). A row's number is the order to run it. A red line
marks the move into the series repository (Pinfold's F-23): above it, the work done in this
repository; below it, the work that happens in Pinfold's repository after the move. Pinfold's
cards show on the page as rows marked Pinfold, linking to Pinfold's issues; Pinfold's own tracker
page owns them, and the series plan is in Pinfold's `docs/series/`.

The page builds its rows from GitHub, as Pinfold's `docs/line/README.md` describes. The order is
Sixth Stone's line file, `docs/line/sixthstone.md` in Pinfold's repository (F-23 moves it to
`games/sixthstone/docs/line.md`). Each row's title, state, labels, waits and pull request come
from its card. A card's "Depends on" is the only list of what it waits for, so keep it true.

- **A new card gets its place before it is opened.** From what it waits for and what waits for
  it, choose the section and the task it runs right after. Write it in the card as
  `**Place in the line:** <section>, after <ID>`, and make "Depends on" agree. The page shows it
  there at the next build. Its row in the line file is a small PR in Pinfold's repository that
  adds the ID after that task.
- **Work on the core or on the move is carded in Pinfold's repository,** placed in Pinfold's line
  (Pinfold's `CLAUDE.md`, "The line"), never here. A gap in the core that a task here finds is
  noted in the PR; Pinfold's F-19 turns such gaps into core cards.
- **If its place isn't clear,** put it in "Parked and on demand" and ask the owner in the PR.
- **A change of order** (a card moves, a section or step changes) is an edit of
  `docs/line/sixthstone.md`, in a small PR in Pinfold's repository. Link it from this task's PR.
- **Update the page last** (session protocol, step 7), from a checkout of Pinfold's repository
  on its latest `main`:
  1. Build it: `python3 docs/line/build.py sixthstone` (`--local` when the line file's change is
     not merged yet). Fix what it prints under "check" that this task caused: a row that waits
     for a row below it, a card nothing places.
  2. Publish `build/line/sixthstone/line.json` to the page with `publish_files`, in patch mode so
     `notes.html` stays.
  3. By hand, in the page's `notes.html` (`edit_version` with `path: notes.html`): set this
     task's row note to what its PR did and what waits for the owner, and remove the notes of
     closed cards. A row note is `<p data-row="ID">`; a Pinfold card's is `dots-<ID>`.

  Closed rows, new rows, titles and waits need no edit. If the session can't publish, say so in
  the PR.

## Task IDs

Every task has one name: its **ID**, a letter and a number, e.g. G-01. The letter is the phase:
F foundation, P POC, B brand, D design, G game design and engine, A app, V visuals and sound,
C money, Q quality, R release, X open decisions. A new issue takes the next free number of its
letter, and its title starts with the ID (`G-05 Measure Pebble and Twin Spin`).

Refer to tasks only by ID, in chat, docs, code comments, commits and PRs. Issue numbers appear
only where GitHub needs them: `Closes #<number>` and `gh` commands. Decision records keep their
own four-digit numbers (decision 0001); those are documents, not tasks.

## Rules

- **Status lives only in GitHub Issues.** Never write task status ("done", "in progress",
  "not started", counts of finished tasks) into docs or code comments.
- **The engine stays free of Android code** and depends on nothing but the Kotlin standard
  library, so it moves into the series repository unchanged and runs the same in an app, the CLI
  and a future server.
- **Decisions** go in `docs/decisions/`, one short file each (Context, Decision, Consequences).
  Changing a settled decision means a new record, not an edit of the old one.
- **Numbers in "Done when"** are targets. If one turns out wrong, change it in the issue and say
  so in the PR; don't change it silently in code.
- **Writing:** plain English, short sentences, no jargon a newcomer would not know. Docs describe
  how things are, not the history of how they got there.
- **Commits** use the GitHub noreply identity `Pavelya <3656025+Pavelya@users.noreply.github.com>`
  (set in the repository's git config; set it there if missing). CI fails on any other address.
  Merges into `main` are squash-only.
