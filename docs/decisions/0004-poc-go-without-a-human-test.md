# 0004: POC go without a human test

**Date:** 2026-12-01 · **Status:** accepted

## Context

The plan held campaign work back until a POC test: a plain Sim game played by 5 to 10 people for
a week, judged on four questions with pass marks set in the [charter](../poc/README.md). The owner
has no time to run a test with people now.

The engine can play against itself. The solver, the computer with its best-move-share dial, and
the difficulty bench's three stand-in players (weak, average and strong) can play any number of
games. But the four questions are about people, so simulated play answers only part of them:

| Question | What simulated play can show | What it can't |
| --- | --- | --- |
| Q1 Do people come back? | Nothing | Whether anyone wants another game |
| Q2 Can they say why they lost? | That the solver finds a turning point in every lost game | Whether a player understands it |
| Q3 Is 6 points deep enough? | Whether stronger stand-ins beat weaker ones by clear margins, on 6 and on 7 points | Whether people get bored of 6 points |
| Q4 Does the danger warning help? | Nothing | Whether it helps or spoils the game |

## Decision

- **Go.** Campaign work starts without the test with people: G-05, G-06, G-07 and the rest of
  the work after "go" in [start-here](../start-here.md#first-tasks).
- **Simulated players tune the engine and every level.** The solver proves every level can be
  won. The difficulty bench (G-06) plays every level with the weak, average and strong
  stand-ins, and CI checks each level's targets. Before the closed test, this is the only check
  on difficulty.
- **The four questions move to the closed test before launch.** The closed test build records
  the charter's log and shows its in-app survey, and the pass marks stay as they are. The closed
  test task adapts the charter's days and tester numbers to the closed test (12 testers or more
  for 14 days, where Google Play requires it).
- **P-02, the separate POC build, is dropped.** Its parts (free play on 5, 6 and 7 points, the
  dial, two players on one phone, Snip, the turning-point replay) are built in the app tasks.
- **X-03 (7 points sooner) stays open** with its default, 7 points from World 6. The bench's
  numbers on 6 and 7 points inform it, and the closed test settles it.

## Consequences

- The risk the POC was there to remove remains. The campaign, pictures and music may be built
  for a game people don't come back to. The first numbers from people come at the closed test,
  after most of the work is done.
- "Stop" is no longer a realistic outcome. If the closed test fails Q1 or Q2, it is fixed before
  launch (the dial, the turning-point replay, the danger warning's default), and the launch date
  may move.
- Until the closed test, the danger warning follows start-here: on in World 1, off for 3 stars,
  off in World 8.
- The closed test needs real testers in any case, so recruiting them stays the owner's work.
- Before the closed test, a CLI command must read the logs and print each question's numbers.
- If the owner has time for a test with people while the campaign is still early, the charter can
  run as written once there is a build to install.
