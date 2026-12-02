# Sixth Stone

Sixth Stone is a future Android game built on the paper-and-pencil game *Sim*: two players take
turns drawing lines between six points, and whoever closes a triangle in their own colour loses.
This repository holds its rules, solver and computer opponent as plain Kotlin, and a terminal
version. There is no Android app here: the app is built later on the series' shared core, and this
repository's code moves there (F-03).

**The plan is [`docs/start-here.md`](docs/start-here.md).** Read it before planning anything.

## Layout

| Path | What it is |
|------|------------|
| `engine/` | Pure Kotlin/JVM library, package `sixthstone.engine`: rules, solver, computer opponent. The Kotlin standard library only, no Android code. |
| `cli/` | Terminal game and tools, package `sixthstone.cli`. Built on `engine`. |
| `gradle/libs.versions.toml` | Every dependency version. Dependabot updates it; don't bump versions by hand unless the task asks for it. |
| `docs/start-here.md` | The plan: the game, its rules, the solver, charms, worlds, first tasks, open decisions. Task cards are issues. |
| `docs/engine.md` | The solver and the computer: what a value means, how 6 and 7 points are searched during play, measured sizes and times. |
| `docs/design/` | Design pages: worlds, picture prompts (`illustrations.md`), sound prompts (`sound.md`). |
| `docs/decisions/` | One file per settled decision, `NNNN-short-title.md`. |
| `docs/drafts/` | Text drafted here for another repository, such as the body of Pinfold's G-30 issue. |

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
   change in this PR.
5. **Run the CI command** before pushing.
6. **Open a PR** with `gh pr create`, following `.github/pull_request_template.md`: `Closes #<number>`,
   what changed, and the issue's "Done when" checklist copied with each item ticked or explained.
   Items that only a person can check stay unticked, with a note on what they should do.
7. **The owner merges.** Never run `gh pr merge`, never push to `main`, never force-push.
   After review comments, add commits to the same branch.

Labels: `agent` (checkable from the repository, CI or a script), `human` (needs the owner's eyes
or taste), `blocked`, `decision` (closes with a record in `docs/decisions/`).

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
